package com.example.restaurantreviews.data

/** Aggregate numbers for a set of reviews. Pure Kotlin so it can be unit tested. */
data class ReviewStats(
    val count: Int = 0,
    val average: Double = 0.0,
    /** star value (1..5) -> number of reviews */
    val distribution: Map<Int, Int> = (1..5).associateWith { 0 },
    val foodAverage: Double? = null,
    val serviceAverage: Double? = null,
    val ambienceAverage: Double? = null,
    val unreplied: Int = 0,
    val flagged: Int = 0,
) {
    /** Share of reviews that have an owner reply, 0.0..1.0 */
    val replyRate: Double get() = if (count == 0) 0.0 else (count - unreplied).toDouble() / count

    companion object {
        fun from(reviews: List<Review>): ReviewStats {
            if (reviews.isEmpty()) return ReviewStats()
            return ReviewStats(
                count = reviews.size,
                average = reviews.map { it.rating }.average(),
                distribution = (1..5).associateWith { star -> reviews.count { it.rating == star } },
                foodAverage = reviews.mapNotNull { it.foodRating }.averageOrNull(),
                serviceAverage = reviews.mapNotNull { it.serviceRating }.averageOrNull(),
                ambienceAverage = reviews.mapNotNull { it.ambienceRating }.averageOrNull(),
                unreplied = reviews.count { it.ownerReply == null },
                flagged = reviews.count { it.isFlagged },
            )
        }

        private fun List<Int>.averageOrNull(): Double? = if (isEmpty()) null else average()
    }
}
