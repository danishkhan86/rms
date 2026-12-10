package com.example.restaurantreviews.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "restaurants")
data class Restaurant(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val cuisine: String,
    val address: String,
    val phone: String = "",
    /** 1..4, rendered as $ .. $$$$ */
    val priceLevel: Int = 2,
    val createdAt: Long = System.currentTimeMillis(),
)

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
