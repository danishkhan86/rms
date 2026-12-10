package com.example.restaurantreviews.ui.restaurants

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.restaurantreviews.data.RestaurantWithStats
import com.example.restaurantreviews.data.ReviewRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class RestaurantSort(val label: String) {
    NAME("Name"),
    RATING("Top rated"),
    REVIEWS("Most reviewed"),
    NEEDS_REPLY("Needs reply"),
}

data class RestaurantListUiState(
    val restaurants: List<RestaurantWithStats> = emptyList(),
    val sort: RestaurantSort = RestaurantSort.NAME,
    val isSearching: Boolean = false,
    val isLoading: Boolean = true,
)

class RestaurantListViewModel(repository: ReviewRepository) : ViewModel() {
    private val _query = MutableStateFlow("")
    /** Kept separate from uiState so the search field never lags behind typing. */
    val query: StateFlow<String> = _query.asStateFlow()
    private val sort = MutableStateFlow(RestaurantSort.NAME)

    val uiState: StateFlow<RestaurantListUiState> =
        combine(repository.observeRestaurants(), _query, sort) { all, q, s ->
            val filtered = all.filter {
                q.isBlank() ||
                    it.restaurant.name.contains(q, ignoreCase = true) ||
                    it.restaurant.cuisine.contains(q, ignoreCase = true) ||
                    it.restaurant.address.contains(q, ignoreCase = true)
            }
            val sorted = when (s) {
                RestaurantSort.NAME -> filtered.sortedBy { it.restaurant.name.lowercase() }
                RestaurantSort.RATING -> filtered.sortedByDescending { it.avgRating ?: 0.0 }
                RestaurantSort.REVIEWS -> filtered.sortedByDescending { it.reviewCount }
                RestaurantSort.NEEDS_REPLY -> filtered.sortedByDescending { it.unrepliedCount }
            }
            RestaurantListUiState(sorted, s, isSearching = q.isNotBlank(), isLoading = false)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RestaurantListUiState())

    fun onQueryChange(value: String) { _query.value = value }
    fun onSortChange(value: RestaurantSort) { sort.value = value }
}
