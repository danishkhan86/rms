package com.example.restaurantreviews.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.restaurantreviews.data.Restaurant
import com.example.restaurantreviews.data.Review
import com.example.restaurantreviews.data.ReviewRepository
import com.example.restaurantreviews.data.ReviewStats
import com.example.restaurantreviews.data.places.ApiKeyStore
import com.example.restaurantreviews.data.places.PlacesApi
import com.example.restaurantreviews.ui.longArg
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ReviewFilter(val label: String, val matches: (Review) -> Boolean) {
    ALL("All", { true }),
    NEEDS_REPLY("Needs reply", { it.ownerReply == null }),
    POSITIVE("Positive (4–5★)", { it.rating >= 4 }),
    NEUTRAL("Neutral (3★)", { it.rating == 3 }),
    NEGATIVE("Negative (1–2★)", { it.rating <= 2 }),
    FLAGGED("Flagged", { it.isFlagged }),
}

enum class ReviewSort(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    HIGHEST("Highest rated"),
    LOWEST("Lowest rated"),
}

data class RestaurantDetailUiState(
    val restaurant: Restaurant? = null,
    val stats: ReviewStats = ReviewStats(),
    val reviews: List<Review> = emptyList(),
    val filter: ReviewFilter = ReviewFilter.ALL,
    val sort: ReviewSort = ReviewSort.NEWEST,
    val isLoading: Boolean = true,
)

class RestaurantDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: ReviewRepository,
    keyStore: ApiKeyStore,
    private val placesApi: PlacesApi,
) : ViewModel() {
    /** Google Static Map image of the restaurant (null without a key or location). */
    fun staticMapUrl(r: Restaurant): String? {
        val lat = r.latitude ?: return null
        val lng = r.longitude ?: return null
        return placesApi.staticMapUrl(lat, lng)
    }

    val mapHeaders: Map<String, String> get() = placesApi.authHeaders()

    /** Whether a Google Places key is set (needed to show Google reviews inside the app). */
    val hasKey: StateFlow<Boolean> = keyStore.key.map { it.isNotBlank() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, keyStore.key.value.isNotBlank())

    private val restaurantId = savedStateHandle.longArg("id")
    private val filter = MutableStateFlow(ReviewFilter.ALL)
    private val sort = MutableStateFlow(ReviewSort.NEWEST)

    val uiState: StateFlow<RestaurantDetailUiState> = combine(
        repository.observeRestaurant(restaurantId),
        repository.observeReviews(restaurantId),
        filter,
        sort,
    ) { restaurant, reviews, f, s ->
        val visible = reviews.filter(f.matches).let { list ->
            when (s) {
                ReviewSort.NEWEST -> list.sortedByDescending { it.createdAt }
                ReviewSort.OLDEST -> list.sortedBy { it.createdAt }
                ReviewSort.HIGHEST -> list.sortedWith(compareByDescending<Review> { it.rating }.thenByDescending { it.createdAt })
                ReviewSort.LOWEST -> list.sortedWith(compareBy<Review> { it.rating }.thenByDescending { it.createdAt })
            }
        }
        RestaurantDetailUiState(restaurant, ReviewStats.from(reviews), visible, f, s, isLoading = false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RestaurantDetailUiState())

    fun setFilter(value: ReviewFilter) { filter.value = value }
    fun setSort(value: ReviewSort) { sort.value = value }

    fun saveReply(review: Review, reply: String) = viewModelScope.launch { repository.setReply(review.id, reply) }
    fun toggleFlag(review: Review) = viewModelScope.launch { repository.setFlagged(review.id, !review.isFlagged) }
    fun deleteReview(review: Review) = viewModelScope.launch { repository.deleteReview(review) }

    fun deleteRestaurant(onDeleted: () -> Unit) = viewModelScope.launch {
        repository.deleteRestaurant(restaurantId)
        onDeleted()
    }
}
