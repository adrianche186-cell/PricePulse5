package com.adrian.pricepulse.logic

import kotlin.math.abs

object PriceIntelligence {
    fun nextHours(old: Long?, current: Long?, target: Long?, interval: Int): Int {
        if (current == null || current <= 0) return interval.coerceIn(1, 24)
        if (target != null && target > 0 && current.toDouble() / target in 1.0..1.1) return 1
        if (old != null && old > 0 && abs(current.toDouble() - old) / old >= .05) return 1
        return (interval * 2).coerceIn(3, 24)
    }
    fun rating(prices: List<Long>): String? {
        if (prices.size < 3 || prices.any { it <= 0 }) return null
        val ratio = prices.first() / prices.average()
        return when { ratio < .9 -> "good"; ratio > 1.1 -> "high"; else -> "normal" }
    }
    fun savings(original: Long?, offer: Long?, originalCurrency: String, offerCurrency: String): Long? =
        if (original != null && offer != null && originalCurrency == offerCurrency && originalCurrency != "XXX" && original > offer && offer > 0) original - offer else null
}
