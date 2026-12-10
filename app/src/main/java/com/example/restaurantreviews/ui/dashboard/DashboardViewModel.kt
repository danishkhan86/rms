package com.example.restaurantreviews.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.restaurantreviews.data.RestaurantWithStats
import com.example.restaurantreviews.data.ReviewRepository
import com.example.restaurantreviews.data.ReviewStats
import com.example.restaurantreviews.data.ReviewWithRestaurant
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class DashboardUiState(
    val restaurantCount: Int = 0,
    val stats: ReviewStats = ReviewStats(),
    val needsReply: List<ReviewWithRestaurant> = emptyList(),
    val negative: List<ReviewWithRestaurant> = emptyList(),
    val topRestaurants: List<RestaurantWithStats> = emptyList(),
    val isLoading: Boolean = true,
)

class DashboardViewModel(repository: ReviewRepository) : ViewModel() {
    val uiState: StateFlow<DashboardUiState> =
        combine(repository.observeRestaurants(), repository.observeAllReviews()) { restaurants, reviews ->
            DashboardUiState(
                restaurantCount = restaurants.size,
                stats = ReviewStats.from(reviews.map { it.review }),
                needsReply = reviews.filter { it.review.ownerReply == null && !it.review.isFlagged }.take(5),
                negative = reviews.filter { it.review.rating <= 2 && !it.review.isFlagged }.take(5),
                topRestaurants = restaurants
                    .filter { it.reviewCount > 0 }
                    .sortedByDescending { it.avgRating ?: 0.0 }
                    .take(3),
                isLoading = false,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())
}
