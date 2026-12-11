package com.example.restaurantreviews.data

import kotlinx.coroutines.flow.Flow

/** Single entry point the UI uses for all restaurant and review data. */
class ReviewRepository(
    private val restaurantDao: RestaurantDao,
    private val reviewDao: ReviewDao,
) {
    fun observeRestaurants(): Flow<List<RestaurantWithStats>> = restaurantDao.observeAllWithStats()

    /** Restaurants of one city plus the ones added by hand. */
    fun observeCityRestaurants(cityId: String): Flow<List<RestaurantWithStats>> =
        restaurantDao.observeCityWithStats(cityId)
    fun observeRestaurant(id: Long): Flow<Restaurant?> = restaurantDao.observe(id)
    suspend fun getRestaurant(id: Long): Restaurant? = restaurantDao.get(id)

    suspend fun saveRestaurant(restaurant: Restaurant): Long =
        if (restaurant.id == 0L) restaurantDao.insert(restaurant)
        else restaurantDao.update(restaurant).let { restaurant.id }

    /** Deletes the restaurant and, through the foreign key cascade, all its reviews. */
    suspend fun deleteRestaurant(id: Long) {
        restaurantDao.get(id)?.let { restaurantDao.delete(it) }
    }

    fun observeReviews(restaurantId: Long): Flow<List<Review>> = reviewDao.observeForRestaurant(restaurantId)
    fun observeAllReviews(): Flow<List<ReviewWithRestaurant>> = reviewDao.observeAllWithRestaurant()
    suspend fun getReview(id: Long): Review? = reviewDao.get(id)

    suspend fun saveReview(review: Review): Long =
        if (review.id == 0L) reviewDao.insert(review)
        else reviewDao.update(review).let { review.id }

    suspend fun deleteReview(review: Review) = reviewDao.delete(review)

    /** Saves the owner's reply; a blank reply removes it. */
    suspend fun setReply(reviewId: Long, reply: String?) {
        val text = reply?.trim()?.takeIf { it.isNotEmpty() }
        reviewDao.setReply(reviewId, text, if (text == null) null else System.currentTimeMillis())
    }

    suspend fun setFlagged(reviewId: Long, flagged: Boolean) = reviewDao.setFlagged(reviewId, flagged)
}
