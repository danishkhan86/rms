package com.example.restaurantreviews.ui.discover

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.restaurantreviews.data.SavedPlace
import com.example.restaurantreviews.data.city.CityRepository
import com.example.restaurantreviews.data.places.SearchArea
import com.example.restaurantreviews.data.places.PlaceSummary
import com.example.restaurantreviews.data.places.PlacesRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SearchMode(val label: String) {
    TEXT("Text search"),
    NEARBY("Nearby search"),
}

data class DiscoverUiState(
    /** Null = the first area of the current city */
    val area: SearchArea? = null,
    val mode: SearchMode = SearchMode.TEXT,
    val results: List<PlaceSummary> = emptyList(),
    /** place ID -> area it was found in (our own label, used when saving) */
    val areaOf: Map<String, String> = emptyMap(),
    val nextPageToken: String? = null,
    val resultsLabel: String? = null,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val scanProgress: String? = null,
    val error: String? = null,
)

/** Result of fetching fresh data for a saved Place ID. */
sealed interface SavedSummary {
    data object Loading : SavedSummary
    data class Loaded(val place: PlaceSummary) : SavedSummary
    data class Failed(val message: String) : SavedSummary
}

@OptIn(ExperimentalCoroutinesApi::class)
class DiscoverViewModel(
    private val repository: PlacesRepository,
    private val cities: CityRepository,
) : ViewModel() {
    var state by mutableStateOf(DiscoverUiState())
        private set

    val cityName: String? get() = cities.selectedCity.value?.name

    /** The whole city plus its busiest neighbourhoods. */
    val areas: StateFlow<List<SearchArea>> = cities.selectedCity
        .flatMapLatest { city ->
            if (city == null) flowOf(emptyList())
            else cities.observeAreas(city.id).map { counts -> cities.googleAreas(city, counts) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** The area to search: the one picked, or the first (whole city). */
    fun currentArea(): SearchArea? = state.area?.takeIf { it in areas.value } ?: areas.value.firstOrNull()

    val hasKey: StateFlow<Boolean> = repository.keyStore.key
        .map { it.isNotBlank() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, repository.keyStore.key.value.isNotBlank())

    val saved: StateFlow<List<SavedPlace>> = repository.observeSaved()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val savedIds: StateFlow<Set<String>> = repository.observeSavedIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    /** Fresh, in-memory-only data for saved places (never written to the database). */
    val savedSummaries = mutableStateMapOf<String, SavedSummary>()

    private var searchJob: Job? = null

    fun selectArea(area: SearchArea) { state = state.copy(area = area) }
    fun selectMode(mode: SearchMode) { state = state.copy(mode = mode) }
    fun dismissError() { state = state.copy(error = null) }

    fun search() {
        val area = currentArea() ?: run {
            state = state.copy(error = "Choose your city first (Restaurants → city name at the top).")
            return
        }
        val mode = state.mode
        searchJob?.cancel()
        state = state.copy(isLoading = true, error = null, scanProgress = null)
        searchJob = viewModelScope.launch {
            try {
                val (places, token) = when (mode) {
                    SearchMode.TEXT -> repository.api.textSearch(area).let { it.places to it.nextPageToken }
                    SearchMode.NEARBY -> repository.api.nearbySearch(area) to null
                }
                state = state.copy(
                    results = places,
                    areaOf = places.associate { it.id to area.name },
                    nextPageToken = token,
                    resultsLabel = if (mode == SearchMode.TEXT) "\"${area.textQuery}\"" else "Nearby: ${area.name}",
                    isLoading = false,
                )
            } catch (e: Exception) {
                state = state.copy(isLoading = false, error = e.message ?: "Search failed.")
            }
        }
    }

    fun loadMore() {
        val token = state.nextPageToken ?: return
        val area = currentArea() ?: return
        if (state.isLoadingMore) return
        state = state.copy(isLoadingMore = true, error = null)
        viewModelScope.launch {
            try {
                val page = repository.api.textSearch(area, token)
                val known = state.results.map { it.id }.toSet()
                val fresh = page.places.filter { it.id !in known }
                state = state.copy(
                    results = state.results + fresh,
                    areaOf = state.areaOf + fresh.associate { it.id to area.name },
                    nextPageToken = page.nextPageToken,
                    isLoadingMore = false,
                )
            } catch (e: Exception) {
                state = state.copy(isLoadingMore = false, error = e.message ?: "Could not load more.")
            }
        }
    }

    /** Runs a text search in every area of the city and merges the results without duplicates. */
    fun scanAllAreas() {
        val all = areas.value
        if (all.isEmpty()) {
            state = state.copy(error = "Choose your city first.")
            return
        }
        searchJob?.cancel()
        state = state.copy(isLoading = true, error = null, results = emptyList(), areaOf = emptyMap(), nextPageToken = null)
        searchJob = viewModelScope.launch {
            val merged = LinkedHashMap<String, PlaceSummary>()
            val areaOf = HashMap<String, String>()
            var failures = 0
            all.forEachIndexed { index, area ->
                state = state.copy(scanProgress = "Searching ${area.name} (${index + 1}/${all.size})…")
                try {
                    repository.api.textSearch(area).places.forEach { place ->
                        if (merged.putIfAbsent(place.id, place) == null) areaOf[place.id] = area.name
                    }
                } catch (e: Exception) {
                    failures++
                    if (failures == 1) state = state.copy(error = e.message)
                }
                state = state.copy(results = merged.values.toList(), areaOf = areaOf.toMap())
            }
            state = state.copy(
                isLoading = false,
                scanProgress = null,
                resultsLabel = "All areas · ${merged.size} unique restaurants",
            )
        }
    }

    fun toggleSave(place: PlaceSummary) {
        viewModelScope.launch {
            if (place.id in savedIds.value) repository.remove(place.id)
            else repository.save(place.id, state.areaOf[place.id] ?: currentArea()?.name ?: "Saved")
        }
    }

    fun removeSaved(placeId: String) {
        viewModelScope.launch { repository.remove(placeId) }
        savedSummaries.remove(placeId)
    }

    /** Fetches fresh name/rating for saved IDs we have not loaded in this session. */
    fun loadSavedSummaries(ids: List<String>) {
        val missing = ids.filter { savedSummaries[it] == null || savedSummaries[it] is SavedSummary.Failed }
        if (missing.isEmpty() || !hasKey.value) return
        missing.forEach { savedSummaries[it] = SavedSummary.Loading }
        viewModelScope.launch {
            missing.map { id ->
                async {
                    savedSummaries[id] = try {
                        SavedSummary.Loaded(repository.api.summary(id))
                    } catch (e: Exception) {
                        SavedSummary.Failed(e.message ?: "Could not load")
                    }
                }
            }.awaitAll()
        }
    }
}
