package com.example.restaurantreviews.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.restaurantreviews.data.RestaurantWithStats
import com.example.restaurantreviews.data.ReviewRepository
import com.example.restaurantreviews.data.city.CityRepository
import com.example.restaurantreviews.data.city.Geo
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * What the user is looking for (box 1). Only Restaurants for now; more categories are added
 * by listing them in [ALL] with the place kinds they match.
 */
data class SearchCategory(val id: String, val label: String, val kinds: Set<String>) {
    /** Restaurants added by hand have no kind; they belong to the restaurants category. */
    fun matches(kind: String?): Boolean = if (kind == null) id == RESTAURANTS.id else kind in kinds

    companion object {
        val RESTAURANTS = SearchCategory("restaurants", "Restaurants", setOf("restaurant", "fast_food", "cafe", "food_court"))
        val ALL = listOf(RESTAURANTS)
    }
}

/** Where to look (box 2). */
sealed interface SearchLocation {
    val label: String

    data object Current : SearchLocation {
        override val label = "Current location"
    }

    data class WholeCity(val cityId: String, val cityName: String) : SearchLocation {
        override val label get() = "$cityName (whole city)"
    }

    data class Area(val cityId: String, val cityName: String, val name: String) : SearchLocation {
        override val label get() = "$name, $cityName"
    }
}

data class LocationSuggestion(val location: SearchLocation, val detail: String?)

data class SearchResult(val item: RestaurantWithStats, val distanceMeters: Double?)

/** Where the phone is, for "Current location". */
sealed interface MyPosition {
    data object Unknown : MyPosition
    data object Locating : MyPosition
    data object Unavailable : MyPosition
    data class Known(val latitude: Double, val longitude: Double) : MyPosition
}

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModel(
    reviews: ReviewRepository,
    private val cities: CityRepository,
) : ViewModel() {

    private val _category = MutableStateFlow(SearchCategory.RESTAURANTS)
    val category: StateFlow<SearchCategory> = _category.asStateFlow()

    private val _location = MutableStateFlow<SearchLocation?>(null)
    val location: StateFlow<SearchLocation?> = _location.asStateFlow()

    private val _position = MutableStateFlow<MyPosition>(MyPosition.Unknown)
    val position: StateFlow<MyPosition> = _position.asStateFlow()

    /** Text typed in the location box (suggestions are filtered by it). */
    private val _locationQuery = MutableStateFlow("")
    val locationQuery: StateFlow<String> = _locationQuery.asStateFlow()

    private val areas = cities.selectedCity.flatMapLatest { c ->
        if (c == null) flowOf(emptyList()) else cities.observeAreas(c.id)
    }

    val suggestions: StateFlow<List<LocationSuggestion>> =
        combine(_locationQuery, cities.selectedCity, cities.cities, areas) { q, selected, allCities, areaCounts ->
            val text = q.trim()
            fun ok(label: String) = text.isEmpty() || label.contains(text, ignoreCase = true)
            buildList {
                if (ok(SearchLocation.Current.label)) add(LocationSuggestion(SearchLocation.Current, "Nearest first"))
                if (selected != null) {
                    val whole = SearchLocation.WholeCity(selected.id, selected.name)
                    if (ok(whole.label)) add(LocationSuggestion(whole, null))
                    areaCounts.filter { ok(it.name) }.sortedBy { it.name.lowercase() }.forEach {
                        add(LocationSuggestion(SearchLocation.Area(selected.id, selected.name, it.name), "${it.restaurantCount}"))
                    }
                }
                allCities.filter { it.id != selected?.id && ok(it.name) }.forEach {
                    add(LocationSuggestion(SearchLocation.WholeCity(it.id, it.name), it.country.ifBlank { null }))
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val results: StateFlow<List<SearchResult>> =
        combine(
            combine(reviews.observeRestaurants(), cities.hiddenCityIds) { list, hidden ->
                // Country lock (#14): restaurants of another country's cities are hidden
                list.filter { it.restaurant.cityId == null || it.restaurant.cityId !in hidden }
            },
            _category, _location, _position,
        ) { all, cat, loc, pos ->
            val ofCategory = all.filter { cat.matches(it.restaurant.kind) }
            when (loc) {
                null -> emptyList()
                SearchLocation.Current -> {
                    if (pos !is MyPosition.Known) return@combine emptyList()
                    val withDistance = ofCategory.mapNotNull { item ->
                        val lat = item.restaurant.latitude ?: return@mapNotNull null
                        val lng = item.restaurant.longitude ?: return@mapNotNull null
                        SearchResult(item, Geo.distanceMeters(pos.latitude, pos.longitude, lat, lng))
                    }.sortedBy { it.distanceMeters }
                    // Within 3 km; if that is very few, widen to 10 km
                    val near = withDistance.filter { it.distanceMeters!! <= 3_000 }
                    (if (near.size >= 10) near else withDistance.filter { it.distanceMeters!! <= 10_000 }).take(300)
                }
                is SearchLocation.WholeCity -> ofCategory
                    .filter { it.restaurant.cityId == loc.cityId || it.restaurant.cityId == null }
                    .sortedBy { it.restaurant.name.lowercase() }
                    .map { SearchResult(it, null) }
                is SearchLocation.Area -> ofCategory
                    .filter { it.restaurant.cityId == loc.cityId && it.restaurant.area == loc.name }
                    .sortedBy { it.restaurant.name.lowercase() }
                    .map { SearchResult(it, null) }
            }
        }.flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun selectCategory(value: SearchCategory) { _category.value = value }

    fun onLocationQuery(value: String) { _locationQuery.value = value }

    fun selectLocation(value: SearchLocation) {
        _location.value = value
        _locationQuery.value = ""
        if (value == SearchLocation.Current) locate()
    }

    /** Starting point: current location if allowed, else the selected city. */
    fun start(hasLocationPermission: Boolean) {
        if (_location.value != null) return
        if (hasLocationPermission) {
            selectLocation(SearchLocation.Current)
        } else {
            cities.selectedCity.value?.let { _location.value = SearchLocation.WholeCity(it.id, it.name) }
        }
    }

    fun locationDenied() {
        _position.value = MyPosition.Unavailable
        if (_location.value == SearchLocation.Current) {
            cities.selectedCity.value?.let { _location.value = SearchLocation.WholeCity(it.id, it.name) }
        }
    }

    private fun locate() {
        if (_position.value == MyPosition.Locating) return
        _position.value = MyPosition.Locating
        viewModelScope.launch {
            val here = runCatching { cities.currentLocation() }.getOrNull()
            _position.value = if (here == null) MyPosition.Unavailable else MyPosition.Known(here.latitude, here.longitude)
        }
    }
}
