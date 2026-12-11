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

    /** Cities/towns matching a name, e.g. "Karachi" or "Dubai". */
    suspend fun search(query: String): List<CityCandidate> = withContext(Dispatchers.IO) {
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        val array = JSONArray(
            get("$BASE/search?format=jsonv2&addressdetails=1&accept-language=en&limit=8&featureType=settlement&q=$q")
        )
        (0 until array.length()).mapNotNull { array.optJSONObject(it)?.let(::parse) }.distinctBy { it.id }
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

    private fun get(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IOException("City lookup failed (HTTP $code)")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        private const val BASE = "https://nominatim.openstreetmap.org"
        const val USER_AGENT = "ReviewManager-Android/1.0"
        private const val MAX_HALF_SIZE = 0.3
    }
}
