package com.example.restaurantreviews.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "restaurants",
    indices = [Index(value = ["cityId", "osmId"], unique = true)],
)
data class Restaurant(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val cuisine: String,
    val address: String,
    val phone: String = "",
    /** 1..4, rendered as $ .. $$$$ */
    val priceLevel: Int = 2,
    val createdAt: Long = System.currentTimeMillis(),
    /** City this restaurant was downloaded for; null = added by hand (shown in every city) */
    val cityId: String? = null,
    /** OpenStreetMap id, e.g. "node/123" (OSM data, ODbL licence) */
    val osmId: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    /** OSM amenity: restaurant, fast_food, cafe, food_court */
    val kind: String? = null,
    /** Neighbourhood / suburb name */
    val area: String? = null,
    val website: String? = null,
    val openingHours: String? = null,
    /** Google Place ID: the only Google data we store (allowed indefinitely) */
    val googlePlaceId: String? = null,
    /** GOOGLE_NOT_CHECKED / GOOGLE_LINKED / GOOGLE_NO_MATCH */
    @ColumnInfo(defaultValue = "0") val googleStatus: Int = GOOGLE_NOT_CHECKED,
    val googleCheckedAt: Long? = null,
) {
    companion object {
        const val GOOGLE_NOT_CHECKED = 0
        const val GOOGLE_LINKED = 1
        const val GOOGLE_NO_MATCH = 2
    }
}

fun kindLabel(kind: String?): String? = when (kind) {
    null, "" -> null
    "restaurant" -> "Restaurant"
    "fast_food" -> "Fast food"
    "cafe" -> "Cafe"
    "food_court" -> "Food court"
    else -> kind.replace('_', ' ').replaceFirstChar { it.uppercase() }
}

@Entity(
    tableName = "reviews",
    foreignKeys = [
        ForeignKey(
            entity = Restaurant::class,
            parentColumns = ["id"],
            childColumns = ["restaurantId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("restaurantId")],
)
data class Review(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val restaurantId: Long,
    val reviewerName: String,
    /** Overall rating, 1..5 */
    val rating: Int,
    /** Optional sub-ratings, 1..5 or null when not rated */
    val foodRating: Int? = null,
    val serviceRating: Int? = null,
    val ambienceRating: Int? = null,
    val title: String = "",
    val comment: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    /** The restaurant's public reply, null when not yet answered */
    val ownerReply: String? = null,
    val replyAt: Long? = null,
    /** Marked for moderation (spam, abusive, fake...) */
    val isFlagged: Boolean = false,
)

/** A restaurant row plus aggregate numbers computed in SQL. */
data class RestaurantWithStats(
    @Embedded val restaurant: Restaurant,
    val avgRating: Double?,
    val reviewCount: Int,
    val unrepliedCount: Int,
)

data class ReviewWithRestaurant(
    @Embedded val review: Review,
    val restaurantName: String,
)

/**
 * A Google place the user bookmarked. Only the Place ID is stored (Google allows
 * caching Place IDs indefinitely); names, ratings and photos are fetched fresh.
 */
@Entity(tableName = "saved_places")
data class SavedPlace(
    @PrimaryKey val placeId: String,
    /** Our own label: which Lahore area search it came from */
    val areaName: String,
    val savedAt: Long = System.currentTimeMillis(),
)

/** A city the user picked (from location or search), with its bounding box from OpenStreetMap. */
@Entity(tableName = "cities")
data class City(
    @PrimaryKey val id: String,
    val name: String,
    val country: String,
    val countryCode: String,
    val south: Double,
    val west: Double,
    val north: Double,
    val east: Double,
    val latitude: Double,
    val longitude: Double,
    /** JSON array of {name, lat, lon}: neighbourhoods found in OSM */
    val areasJson: String = "[]",
    val downloadedAt: Long? = null,
) {
    val label: String get() = if (country.isBlank()) name else "$name, $country"
}

data class CityStats(val total: Int, val linked: Int?, val noMatch: Int?)

data class AreaCount(val name: String, val restaurantCount: Int)
