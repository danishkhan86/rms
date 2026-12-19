package com.example.restaurantreviews.ui.restaurants

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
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

/** What the Restaurants tab shows: the short home screen, one area's list, or search results. */
enum class ListMode { HOME, AREA, SEARCH }

/** One row of the area list on the home screen. */
data class AreaEntry(val key: String, val label: String, val count: Int)

/** Restaurants whose names start with the same letter (A–Z, or # for anything else). */
data class LetterGroup(val letter: String, val items: List<RestaurantWithStats>)

data class RestaurantListUiState(
    val mode: ListMode = ListMode.HOME,
    /** Search results, or the opened area's list when it is not sorted by name */
    val restaurants: List<RestaurantWithStats> = emptyList(),
    /** Restaurants the user reviewed or added themselves (home screen) */
    val mine: List<RestaurantWithStats> = emptyList(),
    /** Areas with restaurant counts (home screen); the first entry is "All restaurants" */
    val areaEntries: List<AreaEntry> = emptyList(),
    /** The opened area's restaurants grouped A–Z (when sorted by name) */
    val groups: List<LetterGroup> = emptyList(),
    val sort: RestaurantSort = RestaurantSort.NAME,
    val area: String? = null,
    val areaLabel: String = "",
    val kind: KindFilter = KindFilter.ALL,
    val isFiltering: Boolean = false,
    val isLoading: Boolean = true,
) {
    val isGrouped get() = mode == ListMode.AREA && sort == RestaurantSort.NAME
    val shownCount get() = if (isGrouped) groups.sumOf { it.items.size } else restaurants.size
}

const val AREA_ALL = "\u0000all"
const val AREA_OTHER = "\u0000other"

/** A–Z for Latin names, # for numbers, symbols and other scripts. */
fun letterOf(name: String): String {
    val c = name.trim().firstOrNull()?.uppercaseChar() ?: return "#"
    return if (c in 'A'..'Z') c.toString() else "#"
}

/** Reviewed by the user, or added by hand (not downloaded from the map). */
fun RestaurantWithStats.isMine(): Boolean = reviewCount > 0 || restaurant.osmId == null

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
        city.flatMapLatest { c ->
            if (c != null) reviews.observeCityRestaurants(c.id)
            // No city: every restaurant except those of cities in another country (#14)
            else combine(reviews.observeRestaurants(), cities.hiddenCityIds) { list, hidden ->
                list.filter { it.restaurant.cityId == null || it.restaurant.cityId !in hidden }
            }
        }
            .combine(filters) { all, f ->
                val ofKind = all.filter { f.kind.kinds == null || it.restaurant.kind in f.kind.kinds }
                val base = RestaurantListUiState(
                    sort = f.sort,
                    area = f.area,
                    kind = f.kind,
                    isFiltering = f.query.isNotBlank() || f.kind != KindFilter.ALL,
                    isLoading = false,
                )
                when {
                    f.query.isNotBlank() -> {
                        val found = ofKind.filter {
                            val r = it.restaurant
                            r.name.contains(f.query, ignoreCase = true) ||
                                r.cuisine.contains(f.query, ignoreCase = true) ||
                                r.address.contains(f.query, ignoreCase = true) ||
                                r.area?.contains(f.query, ignoreCase = true) == true
                        }
                        base.copy(mode = ListMode.SEARCH, restaurants = sorted(found, f.sort))
                    }
                    f.area != null -> {
                        val inArea = when (f.area) {
                            AREA_ALL -> ofKind
                            AREA_OTHER -> ofKind.filter { it.restaurant.area == null }
                            else -> ofKind.filter { it.restaurant.area == f.area }
                        }
                        val label = when (f.area) {
                            AREA_ALL -> "All restaurants"
                            AREA_OTHER -> "Other (no area)"
                            else -> f.area
                        }
                        if (f.sort == RestaurantSort.NAME) {
                            val groups = sorted(inArea, f.sort)
                                .groupBy { letterOf(it.restaurant.name) }
                                .map { (letter, items) -> LetterGroup(letter, items) }
                                .sortedWith(compareBy({ it.letter == "#" }, { it.letter }))
                            base.copy(mode = ListMode.AREA, areaLabel = label, groups = groups)
                        } else {
                            base.copy(mode = ListMode.AREA, areaLabel = label, restaurants = sorted(inArea, f.sort))
                        }
                    }
                    else -> {
                        val byArea = ofKind.groupingBy { it.restaurant.area }.eachCount()
                        val named = byArea.filterKeys { it != null }
                            .map { (name, count) -> AreaEntry(name!!, name, count) }
                            .sortedWith(compareByDescending<AreaEntry> { it.count }.thenBy { it.label.lowercase() })
                        val other = byArea[null]?.let { AreaEntry(AREA_OTHER, "Other (no area)", it) }
                        val entries = if (ofKind.isEmpty()) emptyList() else
                            listOf(AreaEntry(AREA_ALL, "All restaurants", ofKind.size)) + named + listOfNotNull(other)
                        base.copy(
                            mode = ListMode.HOME,
                            mine = sorted(ofKind.filter { it.isMine() }, f.sort),
                            areaEntries = entries,
                        )
                    }
                }
            }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RestaurantListUiState())

    private val _expanded = MutableStateFlow<Set<String>>(emptySet())
    /** Letter groups the user opened in the current area (all closed at first). */
    val expanded: StateFlow<Set<String>> = _expanded.asStateFlow()

    val stats: StateFlow<CityStats> =
        city.flatMapLatest { c -> if (c == null) flowOf(CityStats(0, 0, 0)) else cities.observeStats(c.id) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CityStats(0, 0, 0))

    val download: StateFlow<DownloadState> = cities.download
    val link: StateFlow<LinkProgress> = cities.link

    val hasKey: StateFlow<Boolean> = keyStore.key.map { it.isNotBlank() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, keyStore.key.value.isNotBlank())

    /** "You are now in …" after the country changed (#14). */
    val countryNotice: StateFlow<String?> = cities.countryLock.notice
    fun countryNoticeShown() = cities.countryLock.noticeShown()

    private val _locate = MutableStateFlow(LocateState())
    val locate: StateFlow<LocateState> = _locate.asStateFlow()

    init {
        // A different city has different areas: go back to its home screen
        viewModelScope.launch {
            city.map { it?.id }.distinctUntilChanged().drop(1).collect { selectArea(null) }
        }
    }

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
                    selectArea(null)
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
    fun selectArea(value: String?) {
        area.value = value
        _expanded.value = emptySet()
    }

    fun toggleLetter(letter: String) {
        _expanded.value = _expanded.value.let { if (letter in it) it - letter else it + letter }
    }

    /** From the A–Z bar: open only this letter, so it sits right under the bar. */
    fun showOnlyLetter(letter: String) { _expanded.value = setOf(letter) }
    fun selectKind(value: KindFilter) { kind.value = value }

    fun downloadCity() { city.value?.let(cities::download) }
    fun startLinking() { city.value?.let(cities::startLinking) }
    fun stopLinking() = cities.stopLinking()
    fun retryNoMatch() { city.value?.let(cities::retryNoMatch) }

    private fun sorted(list: List<RestaurantWithStats>, sort: RestaurantSort): List<RestaurantWithStats> =
        when (sort) {
            RestaurantSort.NAME -> list.sortedBy { it.restaurant.name.lowercase() }
            RestaurantSort.RATING -> list.sortedWith(
                compareByDescending<RestaurantWithStats> { it.avgRating ?: 0.0 }.thenByDescending { it.reviewCount }
            )
            RestaurantSort.REVIEWS -> list.sortedByDescending { it.reviewCount }
            RestaurantSort.NEEDS_REPLY -> list.sortedByDescending { it.unrepliedCount }
        }
}
