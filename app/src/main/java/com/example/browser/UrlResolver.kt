package com.example.browser

import com.example.data.model.BrowserTab
import com.example.data.model.SearchEngine
import java.net.URI
import java.net.URLEncoder

object UrlResolver {

    private val ipOrLocalRegex = Regex("^(localhost|(\\d{1,3}\\.){3}\\d{1,3})(:\\d+)?(/.*)?$", RegexOption.IGNORE_CASE)
    private val domainRegex = Regex("^([a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,}(:\\d+)?(/.*)?$")

    fun resolve(input: String, searchEngine: SearchEngine): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty() || trimmed == BrowserTab.NEW_TAB_URL) {
            return BrowserTab.NEW_TAB_URL
        }
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("about:", ignoreCase = true)
        ) {
            return trimmed
        }
        if (trimmed.contains(' ')) {
            return buildSearchUrl(trimmed, searchEngine)
        }
        if (ipOrLocalRegex.matches(trimmed)) {
            return "http://$trimmed"
        }
        if (domainRegex.matches(trimmed)) {
            return "https://$trimmed"
        }
        return buildSearchUrl(trimmed, searchEngine)
    }

    fun buildSearchUrl(query: String, searchEngine: SearchEngine): String {
        val encoded = URLEncoder.encode(query, "UTF-8")
        return searchEngine.searchUrlTemplate.replace("%s", encoded)
    }

    fun displayHost(url: String): String {
        if (url.isBlank() || url == BrowserTab.NEW_TAB_URL) return ""
        return runCatching {
            val host = URI(url).host
            if (!host.isNullOrBlank()) host.removePrefix("www.") else url
        }.getOrDefault(url)
    }

    fun isSecureHttps(url: String): Boolean = url.startsWith("https://", ignoreCase = true)
}
