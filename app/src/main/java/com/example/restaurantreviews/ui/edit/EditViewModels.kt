package com.example.restaurantreviews.ui.edit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.restaurantreviews.data.Restaurant
import com.example.restaurantreviews.data.Review
import com.example.restaurantreviews.data.ReviewRepository
import com.example.restaurantreviews.data.city.CityRepository
import com.example.restaurantreviews.data.city.FoundPlace
import com.example.restaurantreviews.data.kindLabel
import com.example.restaurantreviews.ui.map.MAP_PICK_RESULT
import com.example.restaurantreviews.ui.longArg
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

data class RestaurantForm(
    val name: String = "",
    val cuisine: String = "",
    val address: String = "",
    val phone: String = "",
    val priceLevel: Int = 2,
) {
    val isValid get() = name.isNotBlank() && cuisine.isNotBlank() && address.isNotBlank()
}

/** State of the "Find the restaurant" box on the New restaurant form. */
data class PlaceFinderState(
    val query: String = "",
    val loading: Boolean = false,
    val results: List<FoundPlace> = emptyList(),
    val message: String? = null,
    /** The OpenStreetMap place the user picked; its location and details are saved with the form */
    val picked: FoundPlace? = null,
    /** True when the picked place is already in the app; saving updates it instead of adding a copy */
    val alreadySaved: Boolean = false,
    /** A point the user set on the map ("Add through map"); saved as the restaurant's location */
    val pin: MapPin? = null,
)

/** Location picked on the map, with the address found there. */
data class MapPin(val latitude: Double, val longitude: Double, val address: String?, val area: String?)

class RestaurantEditViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val repository: ReviewRepository,
    private val cityRepository: CityRepository,
) : ViewModel() {
    private val id = savedStateHandle.longArg("id")
    val isEditing = id > 0
    private var original: Restaurant? = null

    var form by mutableStateOf(RestaurantForm())
        private set
    var showErrors by mutableStateOf(false)
        private set
    var finder by mutableStateOf(PlaceFinderState())
        private set

    /** Name of the selected city, shown in the search hint */
    val cityName: String? get() = cityRepository.selectedCity.value?.name

    private var finderJob: Job? = null

    /** The restaurant's current location: map pin, picked place, or the saved one. */
    val currentPoint: Pair<Double, Double>?
        get() {
            finder.pin?.let { return it.latitude to it.longitude }
            finder.picked?.let { return it.place.latitude to it.place.longitude }
            val o = original ?: return null
            val lat = o.latitude ?: return null
            val lng = o.longitude ?: return null
            return lat to lng
        }

    init {
        if (isEditing) viewModelScope.launch {
            repository.getRestaurant(id)?.let {
                original = it
                form = RestaurantForm(it.name, it.cuisine, it.address, it.phone, it.priceLevel)
            }
        }
        // The map picker hands its point back through this screen's saved state
        viewModelScope.launch {
            savedStateHandle.getStateFlow<String?>(MAP_PICK_RESULT, null).collect { value ->
                if (value != null) {
                    savedStateHandle[MAP_PICK_RESULT] = null
                    val parts = value.split(',')
                    val lat = parts.getOrNull(0)?.toDoubleOrNull()
                    val lng = parts.getOrNull(1)?.toDoubleOrNull()
                    if (lat != null && lng != null) onMapPoint(lat, lng)
                }
            }
        }
    }

    /** "Add through map": save this exact point, fill the address, and offer OSM restaurants right there. */
    private fun onMapPoint(latitude: Double, longitude: Double) {
        if (!isEditing) original = null
        runFinder("Looking up this location…") {
            val info = cityRepository.lookupPoint(latitude, longitude, withNearby = !isEditing)
            info.address?.let { form = form.copy(address = it) }
            finder.copy(
                picked = null,
                alreadySaved = false,
                pin = MapPin(latitude, longitude, info.address, info.area),
                results = info.nearby,
                message = when {
                    info.nearby.isNotEmpty() ->
                        "OpenStreetMap has these places at your pin. Tap one to fill the form, or just type the name below."
                    info.address == null -> "Location saved. Could not find the address, please type it below."
                    else -> "Location saved and address filled in. Type the restaurant's name below."
                },
            )
        }
    }

    fun update(newForm: RestaurantForm) { form = newForm }

    fun updateQuery(query: String) { finder = finder.copy(query = query) }

    fun search() {
        val query = finder.query.trim()
        if (query.length < 2) {
            finder = finder.copy(message = "Type the restaurant's name first.")
            return
        }
        runFinder("Searching OpenStreetMap…") {
            val results = cityRepository.findRestaurants(query)
            finder.copy(
                results = results,
                message = if (results.isEmpty()) {
                    "No restaurant called \"$query\" found" + (cityName?.let { " in $it" } ?: "") +
                        ". Try another spelling, \"Near me\", or fill in the form yourself."
                } else {
                    null
                },
            )
        }
    }

    fun nearMe() {
        runFinder("Finding your location…") {
            val results = cityRepository.restaurantsNearMe()
            when {
                results == null -> finder.copy(
                    message = "Location is not available. Turn on location (GPS) and try again.",
                )
                results.isEmpty() -> finder.copy(
                    results = emptyList(),
                    message = "No restaurants found on OpenStreetMap near you. Search by name or fill in the form yourself.",
                )
                else -> finder.copy(results = results, message = null)
            }
        }
    }

    fun locationDenied() {
        finder = finder.copy(message = "Location permission is needed for \"Near me\". You can still search by name.")
    }

    /** Fills the form with the picked restaurant's details. */
    fun pick(place: FoundPlace) {
        finderJob?.cancel()
        viewModelScope.launch {
            val p = place.place
            val cityId = cityRepository.selectedCity.value?.id
            val existing = cityRepository.existingRestaurant(cityId, p.osmId)
            original = existing
            form = RestaurantForm(
                name = p.name,
                cuisine = p.cuisine ?: kindLabel(p.kind) ?: "Restaurant",
                address = place.address,
                phone = p.phone.orEmpty(),
                priceLevel = existing?.priceLevel ?: form.priceLevel,
            )
            finder = finder.copy(
                picked = place, results = emptyList(), message = null, alreadySaved = existing != null, pin = null,
            )
        }
    }

    fun clearPick() {
        if (!isEditing) original = null
        finder = PlaceFinderState(query = finder.query)
        form = RestaurantForm()
    }

    private fun runFinder(loadingMessage: String, block: suspend () -> PlaceFinderState) {
        finderJob?.cancel()
        finder = finder.copy(loading = true, message = loadingMessage, results = emptyList())
        finderJob = viewModelScope.launch {
            finder = try {
                block().copy(loading = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                finder.copy(loading = false, message = e.message ?: "Search failed. Check the internet and try again.")
            }
        }
    }

    fun save(onSaved: () -> Unit) {
        if (!form.isValid) { showErrors = true; return }
        viewModelScope.launch {
            var base = original ?: Restaurant(name = "", cuisine = "", address = "")
            val picked = finder.picked
            val pin = finder.pin
            if (picked == null && pin != null) {
                base = base.copy(
                    cityId = base.cityId ?: cityRepository.selectedCity.value?.id,
                    latitude = pin.latitude,
                    longitude = pin.longitude,
                    area = pin.area ?: base.area,
                )
            }
            if (picked != null) {
                val p = picked.place
                base = base.copy(
                    cityId = base.cityId ?: cityRepository.selectedCity.value?.id,
                    osmId = p.osmId,
                    latitude = p.latitude,
                    longitude = p.longitude,
                    kind = p.kind,
                    area = picked.area ?: base.area,
                    website = p.website ?: base.website,
                    openingHours = p.openingHours ?: base.openingHours,
                )
            }
            repository.saveRestaurant(
                base.copy(
                    name = form.name.trim(),
                    cuisine = form.cuisine.trim(),
                    address = form.address.trim(),
                    phone = form.phone.trim(),
                    priceLevel = form.priceLevel,
                )
            )
            onSaved()
        }
    }
}

data class ReviewForm(
    val reviewerName: String = "",
    val rating: Int = 0,
    val foodRating: Int = 0,
    val serviceRating: Int = 0,
    val ambienceRating: Int = 0,
    val title: String = "",
    val comment: String = "",
) {
    val isValid get() = reviewerName.isNotBlank() && rating in 1..5
}

class ReviewEditViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: ReviewRepository,
) : ViewModel() {
    private val restaurantId = savedStateHandle.longArg("restaurantId")
    private val reviewId = savedStateHandle.longArg("reviewId")
    val isEditing = reviewId > 0
    private var original: Review? = null

    var restaurantName by mutableStateOf("")
        private set
    var form by mutableStateOf(ReviewForm())
        private set
    var showErrors by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch {
            restaurantName = repository.getRestaurant(restaurantId)?.name.orEmpty()
            if (isEditing) {
                repository.getReview(reviewId)?.let {
                    original = it
                    form = ReviewForm(
                        reviewerName = it.reviewerName,
                        rating = it.rating,
                        foodRating = it.foodRating ?: 0,
                        serviceRating = it.serviceRating ?: 0,
                        ambienceRating = it.ambienceRating ?: 0,
                        title = it.title,
                        comment = it.comment,
                    )
                }
            }
        }
    }

    fun update(newForm: ReviewForm) { form = newForm }

    fun save(onSaved: () -> Unit) {
        if (!form.isValid) { showErrors = true; return }
        viewModelScope.launch {
            val base = original ?: Review(restaurantId = restaurantId, reviewerName = "", rating = 0)
            repository.saveReview(
                base.copy(
                    reviewerName = form.reviewerName.trim(),
                    rating = form.rating,
                    foodRating = form.foodRating.takeIf { it > 0 },
                    serviceRating = form.serviceRating.takeIf { it > 0 },
                    ambienceRating = form.ambienceRating.takeIf { it > 0 },
                    title = form.title.trim(),
                    comment = form.comment.trim(),
                )
            )
            onSaved()
        }
    }
}
