package com.adrian.pricepulse.ui.compare

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adrian.pricepulse.data.dao.ProductDao
import kotlinx.coroutines.flow.*

class CompareViewModel(productId: Long, dao: ProductDao) : ViewModel() {
    private val product = dao.observeProducts().map { rows -> rows.firstOrNull { it.id == productId } }
    val productTitle = product.map { it?.title }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val results: StateFlow<List<CompareUiResult>> = combine(dao.observeCompareResults(productId), product) { rows, p ->
        val distinct = rows.distinctBy { it.url }.sortedWith(compareBy({ (it.confidence ?: 0) < 85 }, { it.currency }, { it.price ?: Long.MAX_VALUE }))
        val cheapest = distinct.filter { (it.confidence ?: 0) >= 85 && it.inStock == true && it.currency != "XXX" && it.price != null }.groupBy { it.currency }.mapValues { it.value.minOf { x -> x.price!! } }
        distinct.map { e ->
            val saving = if ((e.confidence ?: 0) >= 85 && e.inStock == true) com.adrian.pricepulse.logic.PriceIntelligence.savings(p?.currentPrice, e.price, p?.currency.orEmpty(), e.currency) else null
            CompareUiResult(e.id, e.storeName, e.title, e.url, e.imageUrl, e.price?.let { String.format("%.2f %s", it / 100.0, e.currency) } ?: "—", e.currency, e.confidence, e.inStock,
                e.price != null && cheapest[e.currency] == e.price && (e.confidence ?: 0) >= 85 && e.inStock == true,
                saving?.let { String.format("%.2f %s (%.1f%%)", it / 100.0, e.currency, it * 100.0 / p!!.currentPrice!!) })
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
data class CompareUiResult(val id: Long, val storeName: String, val title: String?, val url: String, val imageUrl: String?, val priceText: String,
    val currency: String, val confidence: Int?, val inStock: Boolean?, val best: Boolean, val saving: String?)
