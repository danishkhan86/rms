package com.example.restaurantreviews.data.osm

import com.example.restaurantreviews.data.places.LahoreAreas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Downloads every named restaurant / fast food / cafe in Lahore from OpenStreetMap (free, no key). */
class OverpassApi {

    suspend fun fetchLahore(): List<OsmRestaurant> = withContext(Dispatchers.IO) {
        val problems = mutableListOf<String>()
        for (endpoint in ENDPOINTS) {
            for (attempt in 0..1) {
                try {
                    val body = get(endpoint, QUERY).trimStart()
                    if (!body.startsWith("{")) {
                        // Overpass sends an XML/HTML page when it is busy or the request failed
                        throw IOException(describeNonJson(body))
                    }
                    val json = JSONObject(body)
                    val remark = json.optString("remark")
                    val elements = json.optJSONArray("elements")
                    if (remark.contains("error", ignoreCase = true) && (elements == null || elements.length() == 0)) {
                        throw IOException("server busy: ${remark.take(120)}")
                    }
                    val list = parse(json)
                    if (list.isNotEmpty()) return@withContext list
                    throw IOException("server returned no restaurants")
                } catch (e: IOException) {
                    problems += "${hostOf(endpoint)}: ${e.message}"
                } catch (e: JSONException) {
                    problems += "${hostOf(endpoint)}: unreadable response"
                }
                if (attempt == 0) delay(3_000)
            }
        }
        throw IOException(
            "OpenStreetMap servers are busy or unreachable. Please try again in a few minutes.\n" +
                problems.takeLast(4).joinToString("\n")
        )
    }

    private fun get(endpoint: String, query: String): String {
        val url = endpoint + "?data=" + URLEncoder.encode(query, "UTF-8")
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 20_000
            readTimeout = 180_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "ReviewManager-Android/1.0 (restaurant list for Lahore)")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IOException(
                    when (code) {
                        429 -> "too many requests (HTTP 429)"
                        504 -> "server timeout (HTTP 504)"
                        else -> "HTTP $code"
                    }
                )
            }
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    /** Pulls a short human-readable reason out of an Overpass XML/HTML error page. */
    private fun describeNonJson(body: String): String {
        val remark = Regex("<remark>(.*?)</remark>", RegexOption.DOT_MATCHES_ALL).find(body)?.groupValues?.get(1)
        val text = (remark ?: body)
            .replace(Regex("<[^>]+>"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return "server sent an error page: " + text.take(120).ifBlank { "no details" }
    }

    private fun hostOf(url: String) = runCatching { URL(url).host }.getOrDefault(url)

    private fun parse(json: JSONObject): List<OsmRestaurant> {
        val elements = json.optJSONArray("elements") ?: return emptyList()
        val now = System.currentTimeMillis()
        val result = ArrayList<OsmRestaurant>(elements.length())
        for (i in 0 until elements.length()) {
            val e = elements.optJSONObject(i) ?: continue
            val tags = e.optJSONObject("tags") ?: continue
            val name = tags.optString("name:en").ifBlank { tags.optString("name") }.trim()
            if (name.isEmpty()) continue
            val center = e.optJSONObject("center")
            val lat = if (e.has("lat")) e.optDouble("lat") else center?.optDouble("lat") ?: continue
            val lon = if (e.has("lon")) e.optDouble("lon") else center?.optDouble("lon") ?: continue
            if (lat.isNaN() || lon.isNaN()) continue

            fun tag(vararg keys: String): String? =
                keys.asSequence().map { tags.optString(it).trim() }.firstOrNull { it.isNotEmpty() }

            val address = listOfNotNull(
                listOfNotNull(tag("addr:housenumber"), tag("addr:street")).joinToString(" ").ifBlank { null },
                tag("addr:suburb", "addr:neighbourhood"),
                tag("addr:city"),
            ).joinToString(", ").ifBlank { null }

            result += OsmRestaurant(
                osmId = "${e.optString("type")}/${e.optLong("id")}",
                name = name,
                latitude = lat,
                longitude = lon,
                kind = tags.optString("amenity"),
                cuisine = tag("cuisine")?.split(';')?.joinToString(", ") { it.trim().replace('_', ' ') },
                phone = tag("phone", "contact:phone"),
                website = tag("website", "contact:website"),
                openingHours = tag("opening_hours"),
                address = address,
                area = nearestArea(lat, lon),
                updatedAt = now,
            )
        }
        return result
    }

    companion object {
        /** Public Overpass instances listed on the OpenStreetMap wiki; tried in order. */
        private val ENDPOINTS = listOf(
            "https://overpass-api.de/api/interpreter",
            "https://overpass.private.coffee/api/interpreter",
            "https://maps.mail.ru/osm/tools/overpass/api/interpreter",
            "https://overpass.kumi.systems/api/interpreter",
        )

        /** Lahore bounding box (south, west, north, east). */
        private const val QUERY =
            "[out:json][timeout:150];" +
                "nwr[\"amenity\"~\"^(restaurant|fast_food|cafe|food_court)$\"][\"name\"](31.30,74.10,31.70,74.55);" +
                "out center tags;"

        /** Assigns the closest predefined Lahore area if within 1.5x its radius, else "Other". */
        fun nearestArea(lat: Double, lon: Double): String =
            LahoreAreas.all
                .map { it to distanceMeters(lat, lon, it.latitude, it.longitude) }
                .filter { (area, d) -> d <= area.radiusMeters * 1.5 }
                .minByOrNull { it.second }
                ?.first?.name ?: "Other"

        private fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val r = 6_371_000.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
            return 2 * r * asin(sqrt(a))
        }
    }
}
