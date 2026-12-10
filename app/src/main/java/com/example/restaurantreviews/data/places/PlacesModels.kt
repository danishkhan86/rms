package com.example.restaurantreviews.data.places

/**
 * Google Places content. These objects are only kept in memory while a screen is
 * open: Google's terms do not allow storing names, ratings, reviews or photos.
 * Only the place ID is saved permanently (see SavedPlace).
 */
data class PlaceSummary(
    val id: String,
    val name: String,
    val address: String,
    val rating: Double?,
    val ratingCount: Int,
    val priceLevel: String?,
)

data class SearchPage(val places: List<PlaceSummary>, val nextPageToken: String?)

data class AuthorAttribution(val name: String, val uri: String?, val photoUri: String?)

data class PlaceReview(
    val rating: Int,
    val text: String,
    val relativeTime: String,
    val author: AuthorAttribution,
)

data class PlacePhoto(val name: String, val attributions: List<AuthorAttribution>)

data class PlaceDetails(
    val id: String,
    val name: String,
    val address: String,
    val typeLabel: String?,
    val rating: Double?,
    val ratingCount: Int,
    val priceLevel: String?,
    val phone: String?,
    val website: String?,
    val googleMapsUri: String?,
    val openNow: Boolean?,
    val openingHours: List<String>,
    val reviews: List<PlaceReview>,
    val photos: List<PlacePhoto>,
)

class PlacesApiException(message: String, val httpCode: Int = 0) : Exception(message)
