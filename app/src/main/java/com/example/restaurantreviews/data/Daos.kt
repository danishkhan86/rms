package com.example.restaurantreviews.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RestaurantDao {
    @Query(
        """
        SELECT r.*,
               AVG(v.rating) AS avgRating,
               COUNT(v.id) AS reviewCount,
               SUM(CASE WHEN v.id IS NOT NULL AND v.ownerReply IS NULL THEN 1 ELSE 0 END) AS unrepliedCount
        FROM restaurants r
        LEFT JOIN reviews v ON v.restaurantId = r.id
        GROUP BY r.id
        ORDER BY r.name COLLATE NOCASE
        """
    )
    fun observeAllWithStats(): Flow<List<RestaurantWithStats>>

    @Query(
        """
        SELECT r.*,
               AVG(v.rating) AS avgRating,
               COUNT(v.id) AS reviewCount,
               SUM(CASE WHEN v.id IS NOT NULL AND v.ownerReply IS NULL THEN 1 ELSE 0 END) AS unrepliedCount
        FROM restaurants r
        LEFT JOIN reviews v ON v.restaurantId = r.id
        WHERE r.cityId = :cityId OR r.cityId IS NULL
        GROUP BY r.id
        ORDER BY r.name COLLATE NOCASE
        """
    )
    fun observeCityWithStats(cityId: String): Flow<List<RestaurantWithStats>>

    @Query("SELECT * FROM restaurants WHERE cityId = :cityId AND osmId IS NOT NULL")
    suspend fun osmInCity(cityId: String): List<Restaurant>

    @Insert
    suspend fun insertAll(items: List<Restaurant>)

    @Update
    suspend fun updateAll(items: List<Restaurant>)

    @Query(
        """
        SELECT COUNT(*) AS total,
               SUM(CASE WHEN googleStatus = 1 THEN 1 ELSE 0 END) AS linked,
               SUM(CASE WHEN googleStatus = 2 THEN 1 ELSE 0 END) AS noMatch
        FROM restaurants WHERE cityId = :cityId AND osmId IS NOT NULL
        """
    )
    fun observeCityStats(cityId: String): Flow<CityStats>

    @Query(
        """
        SELECT area AS name, COUNT(*) AS restaurantCount FROM restaurants
        WHERE cityId = :cityId AND area IS NOT NULL
        GROUP BY area ORDER BY restaurantCount DESC
        """
    )
    fun observeAreas(cityId: String): Flow<List<AreaCount>>

    /** Not yet checked with Google, or checked more than a year ago. */
    @Query(
        """
        SELECT * FROM restaurants
        WHERE cityId = :cityId AND latitude IS NOT NULL AND longitude IS NOT NULL
          AND (googleStatus = 0 OR googleCheckedAt < :olderThan)
        ORDER BY name
        """
    )
    suspend fun pendingForLinking(cityId: String, olderThan: Long): List<Restaurant>

    @Query("UPDATE restaurants SET googlePlaceId = :placeId, googleStatus = :status, googleCheckedAt = :checkedAt WHERE id = :id")
    suspend fun setGoogle(id: Long, placeId: String?, status: Int, checkedAt: Long)

    @Query("UPDATE restaurants SET googleStatus = 0 WHERE cityId = :cityId AND googleStatus = 2")
    suspend fun resetNoMatch(cityId: String)

    @Query("SELECT * FROM restaurants WHERE id = :id")
    fun observe(id: Long): Flow<Restaurant?>

    @Query("SELECT * FROM restaurants WHERE id = :id")
    suspend fun get(id: Long): Restaurant?

    @Insert
    suspend fun insert(restaurant: Restaurant): Long

    @Update
    suspend fun update(restaurant: Restaurant)

    @Delete
    suspend fun delete(restaurant: Restaurant)
}

@Dao
interface ReviewDao {
    @Query("SELECT * FROM reviews WHERE restaurantId = :restaurantId ORDER BY createdAt DESC")
    fun observeForRestaurant(restaurantId: Long): Flow<List<Review>>

    @Query(
        """
        SELECT v.*, r.name AS restaurantName
        FROM reviews v
        INNER JOIN restaurants r ON r.id = v.restaurantId
        ORDER BY v.createdAt DESC
        """
    )
    fun observeAllWithRestaurant(): Flow<List<ReviewWithRestaurant>>

    @Query("SELECT * FROM reviews WHERE id = :id")
    suspend fun get(id: Long): Review?

    @Insert
    suspend fun insert(review: Review): Long

    @Update
    suspend fun update(review: Review)

    @Delete
    suspend fun delete(review: Review)

    @Query("UPDATE reviews SET ownerReply = :reply, replyAt = :replyAt WHERE id = :id")
    suspend fun setReply(id: Long, reply: String?, replyAt: Long?)

    @Query("UPDATE reviews SET isFlagged = :flagged WHERE id = :id")
    suspend fun setFlagged(id: Long, flagged: Boolean)
}

@Dao
interface SavedPlaceDao {
    @Query("SELECT * FROM saved_places ORDER BY savedAt DESC")
    fun observeAll(): Flow<List<SavedPlace>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(place: SavedPlace)

    @Query("DELETE FROM saved_places WHERE placeId = :placeId")
    suspend fun delete(placeId: String)
}

@Dao
interface CityDao {
    @Query("SELECT * FROM cities ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<City>>

    @Query("SELECT * FROM cities WHERE id = :id")
    suspend fun get(id: String): City?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(city: City)

    @Query("UPDATE cities SET areasJson = :areasJson, downloadedAt = :downloadedAt WHERE id = :id")
    suspend fun setDownloaded(id: String, areasJson: String, downloadedAt: Long)
}
