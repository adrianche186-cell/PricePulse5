package com.adrian.pricepulse.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.adrian.pricepulse.data.db.PricePulseDatabase
import com.adrian.pricepulse.data.entity.CompareResultEntity
import com.adrian.pricepulse.data.entity.ProductEntity
import com.adrian.pricepulse.data.scraper.HtmlFetcher
import com.adrian.pricepulse.data.scraper.ProductParser
import com.adrian.pricepulse.data.scraper.ScrapeResult
import com.adrian.pricepulse.data.scraper.UniversalScraper
import com.adrian.pricepulse.data.scraper.StoreSearcher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.roundToLong

class CompareCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    private val dao = PricePulseDatabase.get(appContext).productDao()

    private val fetcher = HtmlFetcher()
    private val searcher = StoreSearcher(fetcher)
    private val parser = ProductParser(
        listOf(
            UniversalScraper(fetcher)
        )
    )

    override suspend fun doWork(): Result {
        return try {
            val productId = inputData.getLong(KEY_PRODUCT_ID, NO_PRODUCT_ID)
            if (productId <= 0L) return Result.failure()

            val product = dao.getProductById(productId) ?: return Result.failure()

            val now = System.currentTimeMillis()

            if (searchTerm(product).isBlank()) {
                dao.deleteCompareResults(product.id)
                dao.updateProduct(
                    product.copy(
                        hasCompareResults = false,
                        compareLastChecked = now
                    )
                )
                scheduleNextCompareCheck(
                    productId = product.id,
                    intervalHours = product.compareIntervalHours
                )
                return Result.success()
            }

            setProgress(workDataOf("stage" to "search"))
            val results = searchAcrossStores(
                product = product,
                checkedAt = now
            )

            val previousBest = dao.getCompareResults(product.id).filter { it.currency == product.currency && (it.confidence ?: 0) >= 85 && it.inStock == true }.mapNotNull { it.price }.minOrNull()
            setProgress(workDataOf("stage" to "saving"))
            dao.deleteCompareResults(product.id)

            if (results.isNotEmpty()) {
                dao.insertCompareResults(results)
            }

            val best = results.filter { it.currency == product.currency && (it.confidence ?: 0) >= 85 && it.inStock == true }.minByOrNull { it.price ?: Long.MAX_VALUE }
            val saving = com.adrian.pricepulse.logic.PriceIntelligence.savings(product.currentPrice, best?.price, product.currency, best?.currency.orEmpty())
            if (saving != null && best?.price != null && (previousBest == null || best.price < previousBest)) {
                val label = com.adrian.pricepulse.ui.theme.localized(applicationContext, "Cheaper offer", "Ofertă mai ieftină")
                com.adrian.pricepulse.notifications.NotificationHelper.notifyPriceDrop(applicationContext, product.id.toInt() + 400000, product.id, "$label: ${product.title}", "${best.storeName}: ${best.price / 100.0} ${best.currency}")
            }
            val latest = dao.getProductById(product.id) ?: return Result.success()
            dao.updateProduct(
                latest.copy(
                    hasCompareResults = results.isNotEmpty(),
                    compareLastChecked = now
                )
            )

            if (latest.compareEnabled) scheduleNextCompareCheck(
                productId = product.id,
                intervalHours = product.compareIntervalHours
            )

            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.retry()
        }
    }

    /** Cel mai fiabil identificator pentru cautare: EAN > MPN > SKU. */
    private fun searchTerm(product: ProductEntity): String =
        listOf(product.ean, product.mpn, product.sku)
            .firstOrNull { !it.isNullOrBlank() }
            .orEmpty().ifBlank { listOfNotNull(product.brand, product.model).joinToString(" ").ifBlank { product.title } }

    private suspend fun searchAcrossStores(
        product: ProductEntity,
        checkedAt: Long
    ): List<CompareResultEntity> = coroutineScope {
        val encoded = urlEncode(searchTerm(product))

        val stores = listOf(
            StoreTarget("eMAG", "https://www.emag.ro/search/$encoded"),
            StoreTarget("Altex", "https://altex.ro/cauta/?q=$encoded"),
            StoreTarget("PC Garage", "https://www.pcgarage.ro/cauta/$encoded"),
            StoreTarget("CEL", "https://www.cel.ro/cauta/$encoded"),
            StoreTarget("evoMAG", "https://www.evomag.ro/cauta/$encoded"),
            StoreTarget("Flanco", "https://www.flanco.ro/catalogsearch/result/?q=$encoded"),
            StoreTarget("Vexio", "https://www.vexio.ro/search/$encoded/"),
            StoreTarget("ForIT", "https://www.forit.ro/?q=$encoded"),
            StoreTarget("Media Galaxy", "https://mediagalaxy.ro/cauta/?q=$encoded"),
            StoreTarget("IT Galaxy", "https://www.itgalaxy.ro/cauta/$encoded"),
            StoreTarget("Amazon", "https://www.amazon.de/s?k=$encoded")
        )

        // max 4 magazine in paralel, cu timeout per magazin
        val gate = Semaphore(4)
        val known = stores.map { store ->
            async(Dispatchers.IO) {
                gate.withPermit {
                    withTimeoutOrNull(STORE_TIMEOUT_MS) {
                        searchSingleStore(store, product, checkedAt)
                    }
                }
            }
        }.awaitAll().filterNotNull()
        setProgress(workDataOf("stage" to "discovery"))
        val discovered = withContext(Dispatchers.IO) {
            runCatching { com.adrian.pricepulse.data.scraper.OfferDiscovery(fetcher).discover(searchTerm(product) + " price pret") }.getOrDefault(emptyList())
        }
        val extra = discovered.map { link -> async(Dispatchers.IO) { gate.withPermit {
            withTimeoutOrNull(STORE_TIMEOUT_MS) { evaluateLink(link, product, checkedAt) }
        } } }.awaitAll().filterNotNull()
        (known + extra).distinctBy { it.url.substringBefore('#').trimEnd('/') }.sortedWith(compareBy({ it.currency }, { it.price ?: Long.MAX_VALUE }))
    }

    /**
     * 1) pagina de cautare -> linkuri candidate de produs
     * 2) scrape pe pagina produsului
     * 3) accept doar daca EAN / MPN / SKU coincid cu produsul urmarit
     */
    private suspend fun searchSingleStore(
        store: StoreTarget,
        product: ProductEntity,
        checkedAt: Long
    ): CompareResultEntity? = withContext(Dispatchers.IO) {
        try {
            val terms = listOfNotNull(product.ean, product.mpn, product.sku, product.model, product.title)
            val links = searcher.candidateProductLinks(store.searchUrl, terms)

            for (link in links) {
                ensureActive()
                val result = evaluateLink(link, product, checkedAt, store.storeName)
                if (result != null) return@withContext result
            }
            null
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun evaluateLink(link: String, product: ProductEntity, checkedAt: Long, name: String? = null): CompareResultEntity? = withContext(Dispatchers.IO) {
        val host = runCatching { java.net.URI(link).host?.removePrefix("www.") }.getOrNull() ?: return@withContext null
        if (link.substringBefore('#').trimEnd('/') == product.url.substringBefore('#').trimEnd('/')) return@withContext null
        val data = (parser.parse(link) as? ScrapeResult.Success)?.data ?: return@withContext null
        val originalHost = runCatching { java.net.URI(product.url).host?.removePrefix("www.") }.getOrNull()
        val score = com.adrian.pricepulse.logic.OfferMatcher.score(product, data, host == originalHost)
        if (score < 65 || (data.confidence ?: 0) < 60) return@withContext null
        val price = data.priceValue?.takeIf { it > 0 }?.let { (it * 100).roundToLong() } ?: return@withContext null
        val currency = data.currency ?: "XXX"
        return@withContext CompareResultEntity(productId = product.id, storeName = name ?: host, title = data.title,
            url = link, imageUrl = data.imageUrl, price = price, currency = currency, matchedSku = data.sku,
            matchedEan = data.ean, matchedMpn = data.mpn, matchedBrand = data.brand, matchedModel = data.model,
            lastChecked = checkedAt, confidence = score, inStock = data.inStock)
    }

    private fun scheduleNextCompareCheck(
        productId: Long,
        intervalHours: Int
    ) {
        val delayMillis = intervalHours
            .coerceAtLeast(1)
            .toLong() * 60L * 60L * 1000L

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<CompareCheckWorker>()
            .setConstraints(constraints)
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    KEY_PRODUCT_ID to productId
                )
            )
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                10,
                TimeUnit.MINUTES
            )
            .build()

        WorkManager.getInstance(applicationContext).enqueueUniqueWork(
            compareWorkName(productId),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    private fun normalizeSku(value: String?): String {
        return value
            .orEmpty()
            .trim()
            .uppercase()
            .replace(" ", "")
            .replace("-", "")
            .replace("_", "")
            .replace("/", "")
    }

    private fun urlEncode(value: String): String {
        return URLEncoder.encode(value, Charsets.UTF_8.name())
    }

    private data class StoreTarget(
        val storeName: String,
        val searchUrl: String
    )

    companion object {
        const val KEY_PRODUCT_ID = "productId"
        private const val NO_PRODUCT_ID = -1L
        private const val STORE_TIMEOUT_MS = 45_000L

        fun compareWorkName(productId: Long): String {
            return "pricepulse_compare_check_$productId"
        }
    }
}