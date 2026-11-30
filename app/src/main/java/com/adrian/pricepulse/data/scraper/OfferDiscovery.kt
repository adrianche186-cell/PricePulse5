package com.adrian.pricepulse.data.scraper

import org.jsoup.Jsoup
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder

class OfferDiscovery(private val fetcher: HtmlFetcher) {
    fun discover(query: String): List<String> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val base = "https://html.duckduckgo.com/html/?q=$encoded"
        val doc = Jsoup.parse(fetcher.fetch(base), base)
        return doc.select("a.result__a").mapNotNull { a ->
            val href = a.absUrl("href")
            val target = runCatching {
                val uri = URI(href)
                if (uri.host?.endsWith("duckduckgo.com") == true) {
                    uri.rawQuery?.split('&')?.firstOrNull { it.startsWith("uddg=") }?.substringAfter('=')?.let { URLDecoder.decode(it, "UTF-8") }
                } else href
            }.getOrNull()
            target?.takeIf { runCatching { URI(it).scheme == "https" && !URI(it).host.isNullOrBlank() }.getOrDefault(false) }
        }.distinct().take(16)
    }
}
