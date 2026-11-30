package com.adrian.pricepulse.logic

/** Prices are already filtered to a single currency, chronological order. */
object PriceTrend {
    fun normalized(prices: List<Long>): List<Float> {
        if (prices.isEmpty()) return emptyList()
        val min = prices.minOrNull()!!.toDouble()
        val max = prices.maxOrNull()!!.toDouble()
        if (max == min) return List(prices.size) { .5f }
        return prices.map { ((it.toDouble() - min) / (max - min)).toFloat() }
    }
}
