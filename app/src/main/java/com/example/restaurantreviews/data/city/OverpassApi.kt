package com.example.restaurantreviews.data.city

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/** A restaurant as published on OpenStreetMap. */
data class OsmPlace(
    val osmId: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val kind: String,
    val cuisine: String?,
    val phone: String?,
    val website: String?,
    val openingHours: String?,
    val address: String?,
    /** addr:suburb / addr:neighbourhood tag, if the mapper set one */
    val suburbTag: String?,
)

/** A neighbourhood / suburb point, used to group restaurants into areas. */
data class OsmArea(val name: String, val latitude: Double, val longitude: Double)

data class OsmCityData(val places: List<OsmPlace>, val areas: List<OsmArea>)

/** Downloads named restaurants, fast food places, cafes and neighbourhoods inside a box (free, no key). */
class OverpassApi {

    suspend fun fetch(south: Double, west: Double, north: Double, east: Double): OsmCityData {
        val bbox = String.format(Locale.US, "%.5f,%.5f,%.5f,%.5f", south, west, north, east)
        val query = "[out:json][timeout:180];" +
            "nwr[\"amenity\"~\"^(restaurant|fast_food|cafe|food_court)$\"][\"name\"]($bbox);" +
            "out center;" +
            "node[\"place\"~\"^(suburb|neighbourhood|quarter)$\"][\"name\"]($bbox);" +
            "out;"
        return run(query)
    }

    /** Named restaurants, fast food places and cafes within [radiusMeters] of a point. */
    suspend fun nearby(latitude: Double, longitude: Double, radiusMeters: Int): List<OsmPlace> {
        val around = String.format(Locale.US, "%d,%.6f,%.6f", radiusMeters, latitude, longitude)
        val query = "[out:json][timeout:25];" +
            "nwr[\"amenity\"~\"^(restaurant|fast_food|cafe|food_court)$\"][\"name\"](around:$around);" +
            "out center;"
        return run(query).places
    }

    private suspend fun run(query: String): OsmCityData =
        withContext(Dispatchers.IO) {
            val problems = mutableListOf<String>()
            for (endpoint in ENDPOINTS) {
                for (attempt in 0..1) {
                    try {
                        val body = get(endpoint, query).trimStart()
                        if (!body.startsWith("{")) throw IOException(describeNonJson(body))
                        val json = JSONObject(body)
                        val remark = json.optString("remark")
                        val elements = json.optJSONArray("elements")
                        if (remark.contains("error", ignoreCase = true) && (elements == null || elements.length() == 0)) {
                            throw IOException("server busy: ${remark.take(120)}")
                        }
                        return@withContext parse(json)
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
            readTimeout = 200_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", NominatimApi.USER_AGENT)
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

    private fun parse(json: JSONObject): OsmCityData {
        val elements = json.optJSONArray("elements") ?: return OsmCityData(emptyList(), emptyList())
        val places = ArrayList<OsmPlace>()
        val areas = ArrayList<OsmArea>()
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

            if (tags.has("place") && !tags.has("amenity")) {
                areas += OsmArea(name, lat, lon)
                continue
            }
            val address = listOfNotNull(
                listOfNotNull(tag("addr:housenumber"), tag("addr:street")).joinToString(" ").ifBlank { null },
                tag("addr:suburb", "addr:neighbourhood"),
                tag("addr:city"),
            ).joinToString(", ").ifBlank { null }

            places += OsmPlace(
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
                suburbTag = tag("addr:suburb", "addr:neighbourhood"),
            )
        }
        return OsmCityData(places, areas.distinctBy { it.name })
    }

    private fun describeNonJson(body: String): String {
        val remark = Regex("<remark>(.*?)</remark>", RegexOption.DOT_MATCHES_ALL).find(body)?.groupValues?.get(1)
        val text = (remark ?: body)
            .replace(Regex("<[^>]+>"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return "server sent an error page: " + text.take(120).ifBlank { "no details" }
    }

    private fun hostOf(url: String) = runCatching { URL(url).host }.getOrDefault(url)

    companion object {
        /** Public Overpass instances listed on the OpenStreetMap wiki; tried in order. */
        private val ENDPOINTS = listOf(
            "https://overpass-api.de/api/interpreter",
            "https://overpass.private.coffee/api/interpreter",
            "https://maps.mail.ru/osm/tools/overpass/api/interpreter",
            "https://overpass.kumi.systems/api/interpreter",
        )
    }
}
