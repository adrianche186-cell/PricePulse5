package com.adrian.pricepulse.logic

import com.adrian.pricepulse.data.entity.ProductEntity
import com.adrian.pricepulse.data.scraper.ScrapedProduct
import java.util.Locale

object OfferMatcher {
    private fun norm(s: String?) = s.orEmpty().lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }
    private fun match(a: String?, b: String?) = norm(a).isNotBlank() && norm(a) == norm(b)
    private fun conflict(a: String?, b: String?) = norm(a).isNotBlank() && norm(b).isNotBlank() && !match(a,b)
    private fun variants(s: String?) = Regex("""\b\d+(?:[.,]\d+)?\s*(?:ml|cl|litri|l|kg|g|gb|tb|buc|pcs|pack|cm|mm|w)\b|\b(?:xs|xxl|xl|s|m|l|black|white|blue|red|green|pink|negru|alb|albastru|rosu|roșu|verde|roz)\b""", RegexOption.IGNORE_CASE).findAll(s.orEmpty()).map { norm(it.value) }.toSet()
    private fun tokens(s: String?) = Regex("[\\p{L}\\p{N}]+").findAll(s.orEmpty().lowercase(Locale.ROOT)).map { it.value }.filter { it.length >= 2 }.toSet()
    fun score(p: ProductEntity, d: ScrapedProduct, sameStore: Boolean = false): Int {
        if (conflict(p.ean,d.ean) || conflict(p.brand,d.brand) || conflict(p.mpn,d.mpn)) return 0
        val a = variants(p.title); val b = variants(d.title)
        if (a.isNotEmpty() && b.isNotEmpty() && a != b) return 0
        if (match(p.ean,d.ean)) return 100
        if (match(p.mpn,d.mpn) && match(p.brand,d.brand) && a == b) return 95
        if (sameStore && match(p.sku,d.sku) && a == b) return 95
        val x = tokens(p.title); val y = tokens(d.title)
        val similarity = if ((x union y).isEmpty()) 0.0 else (x intersect y).size.toDouble() / (x union y).size
        return when {
            match(p.brand,d.brand) && match(p.model,d.model) && a == b && similarity >= .75 -> 90
            match(p.title,d.title) && a == b && x.size >= 3 -> 85
            similarity >= .8 && a == b && x.size >= 4 -> 65
            else -> 0
        }
    }
}
