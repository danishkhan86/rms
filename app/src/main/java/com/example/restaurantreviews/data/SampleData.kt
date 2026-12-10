package com.example.restaurantreviews.data

import java.util.concurrent.TimeUnit

/** Demo content inserted on first launch so the app is not empty. */
object SampleData {
    private fun daysAgo(days: Long) = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(days)

    suspend fun seed(repo: ReviewRepository) {
        val bistro = repo.saveRestaurant(
            Restaurant(name = "Saffron Bistro", cuisine = "Indian", address = "12 Market Street", phone = "555-0142", priceLevel = 2)
        )
        val trattoria = repo.saveRestaurant(
            Restaurant(name = "Trattoria Luna", cuisine = "Italian", address = "88 Harbor Road", phone = "555-0199", priceLevel = 3)
        )
        val sushi = repo.saveRestaurant(
            Restaurant(name = "Kumo Sushi Bar", cuisine = "Japanese", address = "5 Station Square", phone = "555-0110", priceLevel = 4)
        )

        listOf(
            Review(restaurantId = bistro, reviewerName = "Aisha R.", rating = 5, foodRating = 5, serviceRating = 5, ambienceRating = 4,
                title = "Best biryani in town", comment = "Fragrant, perfectly spiced and generous portions. Staff were lovely.",
                createdAt = daysAgo(2)),
            Review(restaurantId = bistro, reviewerName = "Tom K.", rating = 3, foodRating = 4, serviceRating = 2,
                title = "Good food, slow service", comment = "Waited 40 minutes for our mains on a quiet Tuesday.",
                createdAt = daysAgo(6),
                ownerReply = "Sorry about the wait, Tom. We were short-staffed that evening and have since added a second cook.",
                replyAt = daysAgo(5)),
            Review(restaurantId = bistro, reviewerName = "Priya S.", rating = 4, foodRating = 5, serviceRating = 4, ambienceRating = 3,
                title = "Lovely dinner", comment = "Butter chicken was excellent. A bit noisy.", createdAt = daysAgo(12)),
            Review(restaurantId = trattoria, reviewerName = "Marco B.", rating = 5, foodRating = 5, serviceRating = 5, ambienceRating = 5,
                title = "Like being in Rome", comment = "Handmade pasta, great wine list, wonderful host.", createdAt = daysAgo(1)),
            Review(restaurantId = trattoria, reviewerName = "Jenny L.", rating = 2, foodRating = 2, serviceRating = 3,
                title = "Disappointing", comment = "The carbonara was cold and the bill had an item we did not order.",
                createdAt = daysAgo(3)),
            Review(restaurantId = trattoria, reviewerName = "BestDeals4U", rating = 1,
                title = "Visit my site", comment = "Cheap watches at my website!!!", createdAt = daysAgo(4), isFlagged = true),
            Review(restaurantId = sushi, reviewerName = "Ken W.", rating = 4, foodRating = 5, serviceRating = 4, ambienceRating = 4,
                title = "Fresh fish", comment = "Omakase was superb, but pricey.", createdAt = daysAgo(8),
                ownerReply = "Thank you Ken! Hope to see you again.", replyAt = daysAgo(7)),
        ).forEach { repo.saveReview(it) }
    }
}
