package com.example.restaurantreviews.data.share

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder

/** What the Google Maps app shared with us: the place name and its link. */
data class SharedPlace(val name: String?, val url: String?)

/**
 * Reads places shared from the Google Maps app ("Share → Review Manager").
 * The shared text is usually the place name followed by a short link (maps.app.goo.gl).
 * We follow the link's redirects (headers only, no page download) to the full Google Maps
 * URL and read the coordinates from it. No Google API is called.
 */
object MapsShare {

    private val URL_REGEX = Regex("""https?://\S+""")

    fun parse(text: String): SharedPlace {
        val url = URL_REGEX.find(text)?.value?.trimEnd('.', ',', ')')
        val beforeUrl = (if (url != null) text.substringBefore(url) else text).trim()
        val firstLine = beforeUrl.lines().map { it.trim() }.firstOrNull { it.isNotEmpty() }
        val name = firstLine
            ?.substringBefore(" · ")
            ?.trim()
            ?.trim('"', '“', '”')
            ?.ifBlank { null }
            ?: url?.let { nameFromUrl(it) }
        return SharedPlace(name, url)
    }

    /** Coordinates written in a full Google Maps URL, preferring the place's own point. */
    fun coordinatesFromUrl(url: String): Pair<Double, Double>? {
        val decoded = runCatching { URLDecoder.decode(url, "UTF-8") }.getOrDefault(url)
        // Place pin: ...!3d31.4697!4d74.2728...
        Regex("""!3d(-?\d+(?:\.\d+)?)!4d(-?\d+(?:\.\d+)?)""").findAll(decoded).lastOrNull()?.let {
            return valid(it.groupValues[1], it.groupValues[2])
        }
        // q=31.4697,74.2728 / query=... / ll=... / destination=...
        Regex("""[?&](?:q|query|ll|destination|center)=(-?\d+(?:\.\d+)?),\s*(-?\d+(?:\.\d+)?)""").find(decoded)?.let {
            return valid(it.groupValues[1], it.groupValues[2])
        }
        // Map view centre: /@31.4697,74.2728,17z
        Regex("""@(-?\d+(?:\.\d+)?),(-?\d+(?:\.\d+)?)""").find(decoded)?.let {
            return valid(it.groupValues[1], it.groupValues[2])
        }
        return null
    }

    /** Place name from ".../maps/place/Craft+Johar+Town/..." */
    fun nameFromUrl(url: String): String? {
        val raw = Regex("""/maps/place/([^/@?]+)""").find(url)?.groupValues?.get(1) ?: return null
        return runCatching { URLDecoder.decode(raw, "UTF-8") }.getOrNull()?.trim()?.ifBlank { null }
    }

    /**
     * Follows redirects of a short link (maps.app.goo.gl, goo.gl/maps) until a URL with
     * coordinates appears. Returns the final URL, or null if it cannot be resolved.
     */
    suspend fun resolve(url: String): String? = withContext(Dispatchers.IO) {
        var current = url
        repeat(8) {
            if (coordinatesFromUrl(current) != null) return@withContext current
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 15_000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) ReviewManager")
            }
            try {
                val code = conn.responseCode
                val location = conn.getHeaderField("Location")
                if (code in 300..399 && !location.isNullOrBlank()) {
                    current = URL(URL(current), location).toString()
                } else {
                    return@withContext current
                }
            } finally {
                conn.disconnect()
            }
        }
        current
    }

    private fun valid(lat: String, lng: String): Pair<Double, Double>? {
        val la = lat.toDoubleOrNull() ?: return null
        val lo = lng.toDoubleOrNull() ?: return null
        if (la !in -90.0..90.0 || lo !in -180.0..180.0 || (la == 0.0 && lo == 0.0)) return null
        return la to lo
    }
}
