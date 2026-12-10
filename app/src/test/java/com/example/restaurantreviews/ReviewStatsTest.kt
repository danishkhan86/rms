package com.example.restaurantreviews

import com.example.restaurantreviews.data.Review
import com.example.restaurantreviews.data.ReviewStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReviewStatsTest {
    private fun review(rating: Int, food: Int? = null, reply: String? = null, flagged: Boolean = false) =
        Review(restaurantId = 1, reviewerName = "x", rating = rating, foodRating = food, ownerReply = reply, isFlagged = flagged)

    @Test
    fun emptyListGivesZeroStats() {
        val stats = ReviewStats.from(emptyList())
        assertEquals(0, stats.count)
        assertEquals(0.0, stats.average, 0.0)
        assertEquals(0.0, stats.replyRate, 0.0)
        assertNull(stats.foodAverage)
    }

    @Test
    fun computesAveragesDistributionAndReplyRate() {
        val stats = ReviewStats.from(
            listOf(
                review(5, food = 4, reply = "thanks"),
                review(4, food = 5),
                review(1, flagged = true),
                review(5),
            )
        )
        assertEquals(4, stats.count)
        assertEquals(3.75, stats.average, 0.001)
        assertEquals(mapOf(1 to 1, 2 to 0, 3 to 0, 4 to 1, 5 to 2), stats.distribution)
        assertEquals(4.5, stats.foodAverage!!, 0.001)
        assertNull(stats.serviceAverage)
        assertEquals(3, stats.unreplied)
        assertEquals(1, stats.flagged)
        assertEquals(0.25, stats.replyRate, 0.001)
    }
}
