package com.example.restaurantreviews.data.osm

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * A Lahore restaurant from OpenStreetMap. OSM data (ODbL licence) may be stored
 * permanently as long as "© OpenStreetMap contributors" is shown.
 * The only Google data kept here is the Place ID, which Google allows to be stored.
 */
@Entity(tableName = "osm_restaurants")
data class OsmRestaurant(
    /** e.g. "node/123456" */
    @PrimaryKey val osmId: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    /** OSM amenity: restaurant, fast_food, cafe, food_court */
    val kind: String,
    val cuisine: String? = null,
    val phone: String? = null,
    val website: String? = null,
    val openingHours: String? = null,
    val address: String? = null,
    /** Nearest Lahore area name, or "Other" */
    val area: String,
    val googlePlaceId: String? = null,
    /** GOOGLE_NOT_CHECKED / GOOGLE_LINKED / GOOGLE_NO_MATCH */
    val googleStatus: Int = GOOGLE_NOT_CHECKED,
    val googleCheckedAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val kindLabel: String
        get() = when (kind) {
            "restaurant" -> "Restaurant"
            "fast_food" -> "Fast food"
            "cafe" -> "Cafe"
            "food_court" -> "Food court"
            else -> kind.replace('_', ' ').replaceFirstChar { it.uppercase() }
        }

    companion object {
        const val GOOGLE_NOT_CHECKED = 0
        const val GOOGLE_LINKED = 1
        const val GOOGLE_NO_MATCH = 2
    }
}

data class OsmStats(
    val total: Int,
    val linked: Int?,
    val noMatch: Int?,
    val lastUpdated: Long?,
)

@Dao
interface OsmRestaurantDao {
    @Query("SELECT * FROM osm_restaurants ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<OsmRestaurant>>

    @Query("SELECT * FROM osm_restaurants")
    suspend fun getAll(): List<OsmRestaurant>

    @Query("SELECT * FROM osm_restaurants WHERE osmId = :osmId")
    fun observe(osmId: String): Flow<OsmRestaurant?>

    @Query(
        """
        SELECT COUNT(*) AS total,
               SUM(CASE WHEN googleStatus = 1 THEN 1 ELSE 0 END) AS linked,
               SUM(CASE WHEN googleStatus = 2 THEN 1 ELSE 0 END) AS noMatch,
               MAX(updatedAt) AS lastUpdated
        FROM osm_restaurants
        """
    )
    fun observeStats(): Flow<OsmStats>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<OsmRestaurant>)

    @Query("DELETE FROM osm_restaurants")
    suspend fun deleteAll()

    /** Not yet checked, or checked more than a year ago (Google recommends refreshing old Place IDs). */
    @Query("SELECT * FROM osm_restaurants WHERE googleStatus = 0 OR googleCheckedAt < :olderThan ORDER BY name")
    suspend fun pendingForLinking(olderThan: Long): List<OsmRestaurant>

    @Query("UPDATE osm_restaurants SET googlePlaceId = :placeId, googleStatus = :status, googleCheckedAt = :checkedAt WHERE osmId = :osmId")
    suspend fun setGoogle(osmId: String, placeId: String?, status: Int, checkedAt: Long)

    @Query("UPDATE osm_restaurants SET googleStatus = 0 WHERE googleStatus = 2")
    suspend fun resetNoMatch()
}
