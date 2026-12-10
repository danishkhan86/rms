package com.example.restaurantreviews.data.places

/**
 * One search returns at most ~20 results per page (60 with paging), so Lahore is
 * split into smaller areas and each one is searched separately.
 * Centres and radii are approximate.
 */
data class LahoreArea(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Double,
) {
    val textQuery: String get() = "restaurants in $name Lahore"
}

object LahoreAreas {
    val all = listOf(
        LahoreArea("Gulberg", 31.5160, 74.3420, 2500.0),
        LahoreArea("DHA", 31.4780, 74.4090, 4000.0),
        LahoreArea("Johar Town", 31.4697, 74.2728, 3000.0),
        LahoreArea("Model Town", 31.4834, 74.3260, 2000.0),
        LahoreArea("Bahria Town", 31.3670, 74.1830, 4000.0),
        LahoreArea("Garden Town", 31.5030, 74.3230, 1500.0),
        LahoreArea("Cantt", 31.5200, 74.3900, 3000.0),
        LahoreArea("Township", 31.4500, 74.3050, 2000.0),
        LahoreArea("Iqbal Town", 31.5110, 74.2870, 2000.0),
        LahoreArea("Wapda Town", 31.4320, 74.2660, 2000.0),
        LahoreArea("Walled City", 31.5820, 74.3150, 2000.0),
    )
}
