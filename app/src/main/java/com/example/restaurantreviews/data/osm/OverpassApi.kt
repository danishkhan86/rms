package com.example.restaurantreviews.data.osm

import com.example.restaurantreviews.data.places.LahoreAreas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
        var lastError: Exception? = null
        for (endpoint in ENDPOINTS) {
            try {
                return@withContext parse(post(endpoint, QUERY))
            } catch (e: IOException) {
                lastError = e
            }
        }
        throw IOException("Could not reach OpenStreetMap. Check your internet and try again. (${lastError?.message})")
    }

    private fun post(endpoint: String, query: String): String {
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 180_000
            doOutput = true
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=utf-8")
            setRequestProperty("User-Agent", "ReviewManager-Android/1.0")
        }
        try {
            conn.outputStream.use { it.write(("data=" + URLEncoder.encode(query, "UTF-8")).toByteArray()) }
            val code = conn.responseCode
            if (code !in 200..299) throw IOException("OpenStreetMap server returned HTTP $code")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun parse(body: String): List<OsmRestaurant> {
        val elements = JSONObject(body).optJSONArray("elements") ?: return emptyList()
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
        private val ENDPOINTS = listOf(
            "https://overpass-api.de/api/interpreter",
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
