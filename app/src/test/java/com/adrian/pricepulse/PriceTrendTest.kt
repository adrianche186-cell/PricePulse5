package com.adrian.pricepulse
import com.adrian.pricepulse.logic.PriceTrend
import org.junit.Assert.*
import org.junit.Test
class PriceTrendTest {
    @Test fun flatHistory() { assertEquals(listOf(.5f, .5f), PriceTrend.normalized(listOf(100L, 100L))) }
    @Test fun descendingHistory() { assertEquals(listOf(1f, .5f, 0f), PriceTrend.normalized(listOf(300L, 200L, 100L))) }
    @Test fun emptyHistory() { assertTrue(PriceTrend.normalized(emptyList()).isEmpty()) }
}
