package com.example.restaurantreviews.data.places

/**
 * A circle to search Google in. One search returns limited results, so a city is
 * split into its neighbourhoods and each one is searched separately.
 */
data class SearchArea(
    val name: String,
    val cityName: String,
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Double,
) {
    val textQuery: String
        get() = if (name == cityName) "restaurants in $cityName" else "restaurants in $name, $cityName"
}
