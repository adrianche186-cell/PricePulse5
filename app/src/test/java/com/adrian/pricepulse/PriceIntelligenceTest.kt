package com.adrian.pricepulse

import com.adrian.pricepulse.logic.PriceIntelligence
import com.adrian.pricepulse.logic.OfferMatcher
import com.adrian.pricepulse.data.entity.ProductEntity
import com.adrian.pricepulse.data.scraper.ScrapedProduct
import org.junit.Assert.*
import org.junit.Test

class PriceIntelligenceTest {
    @Test fun neverCompareDifferentCurrencies() {
        assertNull(PriceIntelligence.savings(10000, 8000, "RON", "EUR"))
        assertNull(PriceIntelligence.savings(10000, 8000, "XXX", "XXX"))
        assertEquals(2000L, PriceIntelligence.savings(10000, 8000, "RON", "RON")!!)
    }
    @Test fun adaptiveChecksReactToChanges() {
        assertEquals(1, PriceIntelligence.nextHours(10000, 8000, null, 6))
        assertEquals(1, PriceIntelligence.nextHours(10000, 10500, 10000, 6))
        assertEquals(12, PriceIntelligence.nextHours(10000, 10000, null, 6))
    }
    @Test fun insufficientHistoryDoesNotGiveRating() {
        assertNull(PriceIntelligence.rating(listOf(100L, 200L)))
        assertEquals("good", PriceIntelligence.rating(listOf(100L, 200L, 200L)))
    }
    @Test fun conflictingVariantRejected() {
        val p = ProductEntity(url = "https://example.com/product", title = "Acme Shampoo 750 ml", brand = "Acme")
        val d = ScrapedProduct(title = "Acme Shampoo 500 ml", imageUrl = null, priceValue = 15.0, currency = "RON", inStock = true, brand = "Acme")
        assertEquals(0, OfferMatcher.score(p, d))
    }
}
