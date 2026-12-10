package com.example.restaurantreviews.ui.osm

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.restaurantreviews.data.Restaurant
import com.example.restaurantreviews.data.ReviewRepository
import com.example.restaurantreviews.data.osm.DownloadState
import com.example.restaurantreviews.data.osm.LinkProgress
import com.example.restaurantreviews.data.osm.OsmRepository
import com.example.restaurantreviews.data.osm.OsmRestaurant
import com.example.restaurantreviews.data.osm.OsmStats
import com.example.restaurantreviews.data.places.ApiKeyStore
import com.example.restaurantreviews.data.places.LahoreAreas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class KindFilter(val label: String, val kinds: Set<String>?) {
    ALL("All", null),
    RESTAURANT("Restaurants", setOf("restaurant", "food_court")),
    FAST_FOOD("Fast food", setOf("fast_food")),
    CAFE("Cafes", setOf("cafe")),
}

data class OsmListUiState(
    val items: List<OsmRestaurant> = emptyList(),
    val area: String? = null,
    val kind: KindFilter = KindFilter.ALL,
    val isLoading: Boolean = true,
)

class OsmListViewModel(
    private val repository: OsmRepository,
    keyStore: ApiKeyStore,
) : ViewModel() {
    /** "All" + predefined areas + "Other" */
    val areas: List<String> = LahoreAreas.all.map { it.name } + "Other"

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()
    private val area = MutableStateFlow<String?>(null)
    private val kind = MutableStateFlow(KindFilter.ALL)

    val uiState: StateFlow<OsmListUiState> =
        combine(repository.observeAll(), _query, area, kind) { all, q, a, k ->
            val items = all.filter { r ->
                (a == null || r.area == a) &&
                    (k.kinds == null || r.kind in k.kinds) &&
                    (q.isBlank() || r.name.contains(q, true) || r.cuisine?.contains(q, true) == true ||
                        r.address?.contains(q, true) == true)
            }
            OsmListUiState(items, a, k, isLoading = false)
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OsmListUiState())

    val stats: StateFlow<OsmStats> = repository.observeStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OsmStats(0, 0, 0, null))

    val download: StateFlow<DownloadState> = repository.download
    val link: StateFlow<LinkProgress> = repository.link

    val hasKey: StateFlow<Boolean> = keyStore.key.map { it.isNotBlank() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, keyStore.key.value.isNotBlank())

    fun onQueryChange(value: String) { _query.value = value }
    fun selectArea(value: String?) { area.value = value }
    fun selectKind(value: KindFilter) { kind.value = value }

    fun downloadLahore() = repository.downloadLahore()
    fun startLinking() = repository.startLinking()
    fun stopLinking() = repository.stopLinking()
    fun retryNoMatch() = repository.retryNoMatch()
}

class OsmDetailViewModel(
    savedStateHandle: SavedStateHandle,
    osmRepository: OsmRepository,
    private val reviewRepository: ReviewRepository,
    keyStore: ApiKeyStore,
) : ViewModel() {
    private val osmId: String = savedStateHandle.get<String>("osmId").orEmpty()

    val restaurant: StateFlow<OsmRestaurant?> = osmRepository.observe(osmId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val hasKey: StateFlow<Boolean> = keyStore.key.map { it.isNotBlank() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, keyStore.key.value.isNotBlank())

    /** Copies OSM data (allowed under ODbL) into "My restaurants" so reviews can be managed. */
    fun addToMyRestaurants(onAdded: (Long) -> Unit) {
        val r = restaurant.value ?: return
        viewModelScope.launch {
            val id = reviewRepository.saveRestaurant(
                Restaurant(
                    name = r.name,
                    cuisine = r.cuisine ?: r.kindLabel,
                    address = r.address ?: "${r.area}, Lahore",
                    phone = r.phone.orEmpty(),
                )
            )
            onAdded(id)
        }
    }
}
