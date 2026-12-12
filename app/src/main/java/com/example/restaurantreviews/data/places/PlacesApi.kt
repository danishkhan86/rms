package com.example.restaurantreviews.data.places

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/**
 * Places API (New), used only for free lookups: Text Search with the field mask "places.id"
 * (IDs Only, no charge). No names, ratings, reviews or photos are requested from Google.
 */
class PlacesApi(private val context: Context, private val keyStore: ApiKeyStore) {

    private val certSha1: String by lazy { AppSignature.sha1(context) }

    /** True when a Places key is set (in Settings or built in). */
    val hasKey: Boolean get() = keyStore.key.value.isNotBlank()

    /**
     * Finds the Google Place ID for a restaurant we already know from OpenStreetMap.
     * Only "places.id" is requested (IDs Only: free, unlimited), and the
     * search is restricted to a ~250 m box around the OSM location.
     */
    suspend fun findPlaceId(name: String, cityName: String, latitude: Double, longitude: Double): String? = withContext(Dispatchers.IO) {
        val dLat = 0.0025
        val dLng = 0.003
        val body = JSONObject().apply {
            put("textQuery", if (cityName.isBlank()) name else "$name, $cityName")
            put("pageSize", 1)
            put("languageCode", "en")
            put(
                "locationRestriction",
                JSONObject().put(
                    "rectangle",
                    JSONObject()
                        .put("low", JSONObject().put("latitude", latitude - dLat).put("longitude", longitude - dLng))
                        .put("high", JSONObject().put("latitude", latitude + dLat).put("longitude", longitude + dLng)),
                ),
            )
        }
        request("POST", "$BASE/places:searchText", "places.id", body)
            .optJSONArray("places").objects().firstOrNull()?.optString("id")?.ifBlank { null }
    }

    /** Headers that let an Android-restricted API key accept requests from this app. */
    fun authHeaders(): Map<String, String> = buildMap {
        put("X-Android-Package", context.packageName)
        if (certSha1.isNotEmpty()) put("X-Android-Cert", certSha1)
    }

    private fun request(method: String, url: String, fieldMask: String, body: JSONObject?): JSONObject {
        val key = keyStore.key.value
        if (key.isBlank()) throw PlacesApiException("Add your Google Places API key in Settings first.")
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("X-Goog-Api-Key", key)
            setRequestProperty("X-Goog-FieldMask", fieldMask)
            authHeaders().forEach { (name, value) -> setRequestProperty(name, value) }
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }
        try {
            if (body != null) conn.outputStream.use { it.write(body.toString().toByteArray()) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val message = runCatching { JSONObject(text).getJSONObject("error").getString("message") }.getOrNull()
                throw PlacesApiException(message ?: "Google Places request failed (HTTP $code).", code)
            }
            return if (text.isBlank()) JSONObject() else JSONObject(text)
        } catch (e: IOException) {
            throw PlacesApiException("Network error. Check your internet connection. (${e.message})")
        } finally {
            conn.disconnect()
        }
    }

    private companion object {
        const val BASE = "https://places.googleapis.com/v1"

        fun JSONArray?.objects(): List<JSONObject> =
            if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }
    }
}
