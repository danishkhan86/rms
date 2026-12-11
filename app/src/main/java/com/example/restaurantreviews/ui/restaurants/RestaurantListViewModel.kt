package com.example.restaurantreviews.ui.restaurants

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.restaurantreviews.data.AreaCount
import com.example.restaurantreviews.data.City
import com.example.restaurantreviews.data.CityStats
import com.example.restaurantreviews.data.RestaurantWithStats
import com.example.restaurantreviews.data.ReviewRepository
import com.example.restaurantreviews.data.city.CityRepository
import com.example.restaurantreviews.data.city.DownloadState
import com.example.restaurantreviews.data.city.LinkProgress
import com.example.restaurantreviews.data.places.ApiKeyStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class RestaurantSort(val label: String) {
    NAME("Name"),
    RATING("Top rated"),
    REVIEWS("Most reviewed"),
    NEEDS_REPLY("Needs reply"),
}

enum class KindFilter(val label: String, val kinds: Set<String>?) {
    ALL("All types", null),
    RESTAURANT("Restaurants", setOf("restaurant", "food_court")),
    FAST_FOOD("Fast food", setOf("fast_food")),
    CAFE("Cafes", setOf("cafe")),
}

data class RestaurantListUiState(
    val restaurants: List<RestaurantWithStats> = emptyList(),
    val sort: RestaurantSort = RestaurantSort.NAME,
    val area: String? = null,
    val kind: KindFilter = KindFilter.ALL,
    val isFiltering: Boolean = false,
    val isLoading: Boolean = true,
)

/** State of finding the default city from the phone's location. */
data class LocateState(val running: Boolean = false, val error: String? = null)

private data class Filters(val query: String, val sort: RestaurantSort, val area: String?, val kind: KindFilter)

@OptIn(ExperimentalCoroutinesApi::class)
class RestaurantListViewModel(
    reviews: ReviewRepository,
    private val cities: CityRepository,
    keyStore: ApiKeyStore,
) : ViewModel() {
    val city: StateFlow<City?> = cities.selectedCity

    private val _query = MutableStateFlow("")
    /** Kept separate from uiState so the search field never lags behind typing. */
    val query: StateFlow<String> = _query.asStateFlow()
    private val sort = MutableStateFlow(RestaurantSort.NAME)
    private val area = MutableStateFlow<String?>(null)
    private val kind = MutableStateFlow(KindFilter.ALL)

    private val filters = combine(_query, sort, area, kind) { q, s, a, k -> Filters(q, s, a, k) }

    val uiState: StateFlow<RestaurantListUiState> =
        city.flatMapLatest { c -> if (c == null) reviews.observeRestaurants() else reviews.observeCityRestaurants(c.id) }
            .combine(filters) { all, f ->
                val filtered = all.filter {
                    val r = it.restaurant
                    (f.area == null || r.area == f.area) &&
                        (f.kind.kinds == null || r.kind in f.kind.kinds) &&
                        (f.query.isBlank() ||
                            r.name.contains(f.query, ignoreCase = true) ||
                            r.cuisine.contains(f.query, ignoreCase = true) ||
                            r.address.contains(f.query, ignoreCase = true))
                }
                val sorted = when (f.sort) {
                    RestaurantSort.NAME -> filtered.sortedBy { it.restaurant.name.lowercase() }
                    RestaurantSort.RATING -> filtered.sortedWith(
                        compareByDescending<RestaurantWithStats> { it.avgRating ?: 0.0 }.thenByDescending { it.reviewCount }
                    )
                    RestaurantSort.REVIEWS -> filtered.sortedByDescending { it.reviewCount }
                    RestaurantSort.NEEDS_REPLY -> filtered.sortedByDescending { it.unrepliedCount }
                }
                RestaurantListUiState(
                    restaurants = sorted,
                    sort = f.sort,
                    area = f.area,
                    kind = f.kind,
                    isFiltering = f.query.isNotBlank() || f.area != null || f.kind != KindFilter.ALL,
                    isLoading = false,
                )
            }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RestaurantListUiState())

    val areas: StateFlow<List<AreaCount>> =
        city.flatMapLatest { c -> if (c == null) flowOf(emptyList()) else cities.observeAreas(c.id) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val stats: StateFlow<CityStats> =
        city.flatMapLatest { c -> if (c == null) flowOf(CityStats(0, 0, 0)) else cities.observeStats(c.id) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CityStats(0, 0, 0))

    val download: StateFlow<DownloadState> = cities.download
    val link: StateFlow<LinkProgress> = cities.link

    val hasKey: StateFlow<Boolean> = keyStore.key.map { it.isNotBlank() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, keyStore.key.value.isNotBlank())

    private val _locate = MutableStateFlow(LocateState())
    val locate: StateFlow<LocateState> = _locate.asStateFlow()

    /** Ask for location automatically only on the very first launch. */
    fun shouldAutoDetect(): Boolean = city.value == null && !cities.autoDetectTried

    fun markAutoDetectTried() { cities.autoDetectTried = true }

    /** Picks the default city from the phone's location and starts its download. */
    fun detectCity() {
        if (_locate.value.running) return
        _locate.value = LocateState(running = true)
        viewModelScope.launch {
            _locate.value = try {
                val candidate = cities.cityAtCurrentLocation()
                if (candidate == null) {
                    LocateState(error = "Could not get your location. Turn on Location, or choose your city by name.")
                } else {
                    cities.addAndSelect(candidate)
                    area.value = null
                    LocateState()
                }
            } catch (e: Exception) {
                LocateState(error = "Could not find your city (${e.message}). Choose it by name instead.")
            }
        }
    }

    fun onLocationDenied() {
        _locate.value = LocateState(error = "Location permission denied. Choose your city by name.")
    }

    fun onQueryChange(value: String) { _query.value = value }
    fun onSortChange(value: RestaurantSort) { sort.value = value }
    fun selectArea(value: String?) { area.value = value }
    fun selectKind(value: KindFilter) { kind.value = value }

    fun downloadCity() { city.value?.let(cities::download) }
    fun startLinking() { city.value?.let(cities::startLinking) }
    fun stopLinking() = cities.stopLinking()
    fun retryNoMatch() { city.value?.let(cities::retryNoMatch) }
}
