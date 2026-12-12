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

/** Minimal client for Places API (New): Text Search, Nearby Search, Place Details. */
class PlacesApi(private val context: Context, private val keyStore: ApiKeyStore) {

    private val certSha1: String by lazy { AppSignature.sha1(context) }

    /** "restaurants in Gulberg, Lahore", biased to the area's circle. Supports paging. */
    suspend fun textSearch(area: SearchArea, pageToken: String? = null): SearchPage = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("textQuery", area.textQuery)
            put("includedType", "restaurant")
            put("strictTypeFiltering", true)
            put("pageSize", 20)
            put("languageCode", "en")
            put("locationBias", JSONObject().put("circle", circle(area)))
            if (pageToken != null) put("pageToken", pageToken)
        }
        val json = request("POST", "$BASE/places:searchText", "$SEARCH_FIELDS,nextPageToken", body)
        SearchPage(
            places = json.optJSONArray("places").objects().map(::parseSummary),
            nextPageToken = json.optString("nextPageToken").ifBlank { null },
        )
    }

    /** Restaurants inside the area's circle (lat/lng + radius, type=restaurant). Max 20, no paging. */
    suspend fun nearbySearch(area: SearchArea): List<PlaceSummary> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("includedTypes", JSONArray().put("restaurant"))
            put("maxResultCount", 20)
            put("rankPreference", "POPULARITY")
            put("languageCode", "en")
            put("locationRestriction", JSONObject().put("circle", circle(area)))
        }
        request("POST", "$BASE/places:searchNearby", SEARCH_FIELDS, body)
            .optJSONArray("places").objects().map(::parseSummary)
    }

    /**
     * Finds the Google Place ID for a restaurant we already know from OpenStreetMap.
     * Only "places.id" is requested (IDs-only, the cheapest Text Search tier), and the
     * search is restricted to a ~250 m box around the OSM location.
     */
    suspend fun findPlaceId(name: String, cityName: String, latitude: Double, longitude: Double): String? = withContext(Dispatchers.IO) {
        val dLat = 0.0025
        val dLng = 0.003
        val body = JSONObject().apply {
            put("textQuery", "$name, $cityName")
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

    /** Small, cheaper lookup used for the saved-places list. */
    suspend fun summary(placeId: String): PlaceSummary = withContext(Dispatchers.IO) {
        parseSummary(request("GET", placeUrl(placeId), SUMMARY_FIELDS, null))
    }

    /** Fresh details, fetched every time the user opens a place. */
    suspend fun details(placeId: String): PlaceDetails = withContext(Dispatchers.IO) {
        val json = request("GET", placeUrl(placeId), DETAIL_FIELDS, null)
        val hours = json.optJSONObject("regularOpeningHours")
        PlaceDetails(
            id = json.optString("id", placeId),
            name = json.displayName(),
            address = json.optString("formattedAddress"),
            typeLabel = json.optJSONObject("primaryTypeDisplayName")?.optString("text")?.ifBlank { null },
            rating = json.doubleOrNull("rating"),
            ratingCount = json.optInt("userRatingCount", 0),
            priceLevel = priceLabel(json.optString("priceLevel")),
            phone = json.stringOrNull("nationalPhoneNumber"),
            website = json.stringOrNull("websiteUri"),
            googleMapsUri = json.stringOrNull("googleMapsUri"),
            openNow = if (hours?.has("openNow") == true) hours.optBoolean("openNow") else null,
            openingHours = hours?.optJSONArray("weekdayDescriptions").strings(),
            reviews = json.optJSONArray("reviews").objects().map { r ->
                PlaceReview(
                    rating = r.optInt("rating", 0),
                    text = r.optJSONObject("text")?.optString("text").orEmpty(),
                    relativeTime = r.optString("relativePublishTimeDescription"),
                    author = parseAttribution(r.optJSONObject("authorAttribution")),
                )
            },
            photos = json.optJSONArray("photos").objects().take(10).map { p ->
                PlacePhoto(
                    name = p.optString("name"),
                    attributions = p.optJSONArray("authorAttributions").objects().map(::parseAttribution),
                )
            },
        )
    }

    /** URL of a Place Photo image; request it with [authHeaders]. */
    fun photoUrl(photoName: String, maxWidthPx: Int = 800): String =
        "$BASE/$photoName/media?maxWidthPx=$maxWidthPx&key=${URLEncoder.encode(keyStore.key.value, "UTF-8")}"

    /**
     * Google Static Maps image of a point with a red marker (Maps Static API; uses the same key).
     * 2:1 image, scale 2 for sharp phone screens. Null when no key is set.
     */
    fun staticMapUrl(latitude: Double, longitude: Double): String? {
        val key = keyStore.key.value
        if (key.isBlank()) return null
        val point = String.format(Locale.US, "%.6f,%.6f", latitude, longitude)
        return "https://maps.googleapis.com/maps/api/staticmap?center=$point&zoom=17&size=640x320&scale=2" +
            "&markers=color:red%7C$point&key=${URLEncoder.encode(key, "UTF-8")}"
    }

    /** Headers that let an Android-restricted API key accept requests from this app. */
    fun authHeaders(): Map<String, String> = buildMap {
        put("X-Android-Package", context.packageName)
        if (certSha1.isNotEmpty()) put("X-Android-Cert", certSha1)
    }

    private fun placeUrl(placeId: String) =
        "$BASE/places/${URLEncoder.encode(placeId, "UTF-8")}?languageCode=en"

    private fun circle(area: SearchArea) = JSONObject()
        .put("center", JSONObject().put("latitude", area.latitude).put("longitude", area.longitude))
        .put("radius", area.radiusMeters)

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

    private fun parseSummary(json: JSONObject) = PlaceSummary(
        id = json.optString("id"),
        name = json.displayName(),
        address = json.optString("formattedAddress"),
        rating = json.doubleOrNull("rating"),
        ratingCount = json.optInt("userRatingCount", 0),
        priceLevel = priceLabel(json.optString("priceLevel")),
    )

    private fun parseAttribution(json: JSONObject?) = AuthorAttribution(
        name = json?.optString("displayName")?.ifBlank { null } ?: "Google user",
        uri = json?.stringOrNull("uri"),
        photoUri = json?.stringOrNull("photoUri"),
    )

    private companion object {
        const val BASE = "https://places.googleapis.com/v1"
        const val SUMMARY_FIELDS = "id,displayName,formattedAddress,rating,userRatingCount,priceLevel"
        const val SEARCH_FIELDS =
            "places.id,places.displayName,places.formattedAddress,places.rating,places.userRatingCount,places.priceLevel"
        const val DETAIL_FIELDS =
            "id,displayName,formattedAddress,primaryTypeDisplayName,rating,userRatingCount,priceLevel," +
                "nationalPhoneNumber,websiteUri,googleMapsUri,regularOpeningHours,reviews,photos"

        fun priceLabel(level: String): String? = when (level) {
            "PRICE_LEVEL_FREE" -> "Free"
            "PRICE_LEVEL_INEXPENSIVE" -> "Inexpensive"
            "PRICE_LEVEL_MODERATE" -> "Moderate"
            "PRICE_LEVEL_EXPENSIVE" -> "Expensive"
            "PRICE_LEVEL_VERY_EXPENSIVE" -> "Very expensive"
            else -> null
        }

        fun JSONObject.displayName(): String = optJSONObject("displayName")?.optString("text").orEmpty()
        fun JSONObject.doubleOrNull(key: String): Double? = if (has(key)) optDouble(key) else null
        fun JSONObject.stringOrNull(key: String): String? = if (has(key)) optString(key).ifBlank { null } else null
        fun JSONArray?.objects(): List<JSONObject> =
            if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }
        fun JSONArray?.strings(): List<String> =
            if (this == null) emptyList() else (0 until length()).map { optString(it) }
    }
}
