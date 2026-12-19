package com.example.restaurantreviews.data.city

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.max
import kotlin.math.min

/** A city found by OpenStreetMap's Nominatim geocoder. */
data class CityCandidate(
    val id: String,
    val name: String,
    val country: String,
    val countryCode: String,
    val description: String,
    val latitude: Double,
    val longitude: Double,
    val south: Double,
    val west: Double,
    val north: Double,
    val east: Double,
)

/** Address found for a map point; [suburb] is used as the restaurant's area. */
data class PointAddress(val text: String, val suburb: String?, val countryCode: String? = null)

/** A place or address found by name. */
data class PlaceHit(val label: String, val latitude: Double, val longitude: Double)

/**
 * Free city lookup (OpenStreetMap Nominatim). Usage policy: identify the app,
 * at most one request per second, no search-as-you-type. We only search on a button press.
 */
class NominatimApi {

    /** The city at a GPS position (used for the default city). */
    suspend fun reverse(latitude: Double, longitude: Double): CityCandidate? = withContext(Dispatchers.IO) {
        val json = JSONObject(
            get("$BASE/reverse?format=jsonv2&zoom=10&addressdetails=1&accept-language=en&lat=$latitude&lon=$longitude")
        )
        if (json.has("error")) null else parse(json)
    }

    /** The country (ISO code, English name) at a GPS position, for the country lock (#14). */
    suspend fun reverseCountry(latitude: Double, longitude: Double): Pair<String, String>? = withContext(Dispatchers.IO) {
        val json = JSONObject(
            get("$BASE/reverse?format=jsonv2&zoom=3&addressdetails=1&accept-language=en&lat=$latitude&lon=$longitude")
        )
        val address = json.optJSONObject("address") ?: return@withContext null
        val code = address.optString("country_code").trim()
        if (code.length != 2) null else code.uppercase() to address.optString("country")
    }

    /** Cities/towns matching a name, e.g. "Karachi", inside [countryCode] when given. */
    suspend fun search(query: String, countryCode: String? = null): List<CityCandidate> = withContext(Dispatchers.IO) {
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        val array = JSONArray(
            get("$BASE/search?format=jsonv2&addressdetails=1&accept-language=en&limit=8&featureType=settlement${cc(countryCode)}&q=$q")
        )
        (0 until array.length()).mapNotNull { array.optJSONObject(it)?.let(::parse) }.distinctBy { it.id }
    }

    /** Street address at a map point, e.g. "12 Main Boulevard, Johar Town, Lahore". */
    suspend fun reverseAddress(latitude: Double, longitude: Double): PointAddress? = withContext(Dispatchers.IO) {
        val json = JSONObject(
            get("$BASE/reverse?format=jsonv2&zoom=18&addressdetails=1&accept-language=en&lat=$latitude&lon=$longitude")
        )
        if (json.has("error")) return@withContext null
        val address = json.optJSONObject("address") ?: JSONObject()
        fun pick(vararg keys: String): String? =
            keys.asSequence().map { address.optString(it).trim() }.firstOrNull { it.isNotEmpty() }
        val street = listOfNotNull(pick("house_number"), pick("road", "pedestrian", "footway"))
            .joinToString(" ").ifBlank { null }
        val suburb = pick("suburb", "neighbourhood", "quarter", "residential")
        val text = listOfNotNull(street, suburb, pick("city", "town", "village"))
            .distinct().joinToString(", ")
            .ifBlank { json.optString("display_name") }
        PointAddress(text, suburb, address.optString("country_code").trim().uppercase().ifBlank { null })
    }

    /** Any place or address (to move the map there), preferring results inside the box. */
    suspend fun searchPlace(
        query: String,
        south: Double?, west: Double?, north: Double?, east: Double?,
        countryCode: String? = null,
    ): List<PlaceHit> = withContext(Dispatchers.IO) {
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        val box = if (south != null && west != null && north != null && east != null) {
            "&viewbox=$west,$north,$east,$south"
        } else {
            ""
        }
        val array = JSONArray(get("$BASE/search?format=jsonv2&accept-language=en&limit=5$box${cc(countryCode)}&q=$q"))
        (0 until array.length()).mapNotNull { i ->
            val o = array.optJSONObject(i) ?: return@mapNotNull null
            val lat = o.optString("lat").toDoubleOrNull() ?: return@mapNotNull null
            val lon = o.optString("lon").toDoubleOrNull() ?: return@mapNotNull null
            PlaceHit(o.optString("display_name"), lat, lon)
        }
    }

    /**
     * Restaurants, fast food places and cafes matching a name (e.g. "Cafe Aylanto"), searched
     * inside the given box when there is one. Called only when the user presses Search.
     */
    suspend fun searchRestaurants(
        query: String,
        south: Double?, west: Double?, north: Double?, east: Double?,
        countryCode: String? = null,
    ): List<OsmPlace> = withContext(Dispatchers.IO) {
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        val box = if (south != null && west != null && north != null && east != null) {
            "&viewbox=$west,$north,$east,$south&bounded=1"
        } else {
            ""
        }
        val array = JSONArray(
            get("$BASE/search?format=jsonv2&addressdetails=1&extratags=1&namedetails=1&accept-language=en&limit=20$box${cc(countryCode)}&q=$q")
        )
        (0 until array.length()).mapNotNull { array.optJSONObject(it)?.let(::parsePlace) }.distinctBy { it.osmId }
    }

    private fun parsePlace(json: JSONObject): OsmPlace? {
        val kind = json.optString("type")
        if (json.optString("category") != "amenity" || kind !in FOOD_KINDS) return null
        val lat = json.optString("lat").toDoubleOrNull() ?: return null
        val lon = json.optString("lon").toDoubleOrNull() ?: return null
        val names = json.optJSONObject("namedetails") ?: JSONObject()
        val name = names.optString("name:en").ifBlank { json.optString("name") }.ifBlank { names.optString("name") }
            .trim().ifEmpty { return null }
        val address = json.optJSONObject("address") ?: JSONObject()
        val extra = json.optJSONObject("extratags") ?: JSONObject()
        fun pick(obj: JSONObject, vararg keys: String): String? =
            keys.asSequence().map { obj.optString(it).trim() }.firstOrNull { it.isNotEmpty() }

        val suburb = pick(address, "suburb", "neighbourhood", "quarter")
        val street = listOfNotNull(pick(address, "house_number"), pick(address, "road")).joinToString(" ").ifBlank { null }
        return OsmPlace(
            osmId = "${json.optString("osm_type")}/${json.optLong("osm_id")}",
            name = name,
            latitude = lat,
            longitude = lon,
            kind = kind,
            cuisine = pick(extra, "cuisine")?.split(';')?.joinToString(", ") { it.trim().replace('_', ' ') },
            phone = pick(extra, "phone", "contact:phone"),
            website = pick(extra, "website", "contact:website"),
            openingHours = pick(extra, "opening_hours"),
            address = listOfNotNull(street, suburb, pick(address, "city", "town", "village"))
                .joinToString(", ").ifBlank { null },
            suburbTag = suburb,
        )
    }

    private fun parse(json: JSONObject): CityCandidate? {
        val lat = json.optString("lat").toDoubleOrNull() ?: return null
        val lon = json.optString("lon").toDoubleOrNull() ?: return null
        val address = json.optJSONObject("address") ?: JSONObject()
        val name = listOf("city", "town", "village", "municipality", "county", "state_district", "state")
            .map { address.optString(it) }
            .firstOrNull { it.isNotBlank() }
            ?: json.optString("name").ifBlank { return null }
        val box = json.optJSONArray("boundingbox")
        // Nominatim order: [south, north, west, east]
        var south = box?.optString(0)?.toDoubleOrNull() ?: (lat - 0.1)
        var north = box?.optString(1)?.toDoubleOrNull() ?: (lat + 0.1)
        var west = box?.optString(2)?.toDoubleOrNull() ?: (lon - 0.1)
        var east = box?.optString(3)?.toDoubleOrNull() ?: (lon + 0.1)
        // Keep the download a sensible size: at most ~33 km in each direction from the centre
        south = max(south, lat - MAX_HALF_SIZE); north = min(north, lat + MAX_HALF_SIZE)
        west = max(west, lon - MAX_HALF_SIZE); east = min(east, lon + MAX_HALF_SIZE)
        // Very small boxes (villages) get a minimum size
        if (north - south < 0.04) { south = lat - 0.02; north = lat + 0.02 }
        if (east - west < 0.04) { west = lon - 0.02; east = lon + 0.02 }

        val osmType = json.optString("osm_type")
        val osmId = json.optLong("osm_id")
        return CityCandidate(
            id = if (osmType.isNotBlank() && osmId != 0L) "$osmType/$osmId" else "%.3f,%.3f".format(lat, lon),
            name = name,
            country = address.optString("country"),
            countryCode = address.optString("country_code").uppercase(),
            description = json.optString("display_name"),
            latitude = lat,
            longitude = lon,
            south = south, west = west, north = north, east = east,
        )
    }

    /** Limits a search to one country (country lock, #14). */
    private fun cc(countryCode: String?): String =
        if (countryCode.isNullOrBlank()) "" else "&countrycodes=${countryCode.lowercase()}"

    private fun get(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IOException("OpenStreetMap lookup failed (HTTP $code)")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        private const val BASE = "https://nominatim.openstreetmap.org"
        const val USER_AGENT = "ReviewManager-Android/1.0"
        private const val MAX_HALF_SIZE = 0.3
        private val FOOD_KINDS = setOf("restaurant", "fast_food", "cafe", "food_court")
    }
}
