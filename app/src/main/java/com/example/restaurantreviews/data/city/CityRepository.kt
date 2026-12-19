package com.example.restaurantreviews.data.city

import android.content.Context
import androidx.room.withTransaction
import com.example.restaurantreviews.data.AppDatabase
import com.example.restaurantreviews.data.AreaCount
import com.example.restaurantreviews.data.City
import com.example.restaurantreviews.data.CityDao
import com.example.restaurantreviews.data.CityStats
import com.example.restaurantreviews.data.Restaurant
import com.example.restaurantreviews.data.RestaurantDao
import com.example.restaurantreviews.data.kindLabel
import com.example.restaurantreviews.data.places.PlacesApi
import com.example.restaurantreviews.data.places.PlacesApiException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.min

/** A restaurant found on OpenStreetMap for the "New restaurant" form. */
data class FoundPlace(
    val place: OsmPlace,
    val address: String,
    val area: String?,
    /** Metres from the phone, for "near me" results */
    val distanceMeters: Double? = null,
)

/** What we know about a point the user picked on the map. */
data class PointInfo(
    val address: String?,
    val area: String?,
    val nearby: List<FoundPlace>,
    /** Set when the point is outside the user's country (country lock, #14): the place must be refused */
    val outsideCountry: String? = null,
)

/** Thrown when a search cannot run because the country is not known yet (#14). */
class CountryUnknownException :
    Exception("Your country is not known yet. Turn on Location (or insert a SIM) and tap \"Use my current location\".")

data class DownloadState(val running: Boolean = false, val message: String? = null, val error: String? = null)

data class LinkProgress(
    val running: Boolean = false,
    val done: Int = 0,
    val total: Int = 0,
    val matched: Int = 0,
    val message: String? = null,
)

/**
 * Cities (any country), the free OpenStreetMap restaurant download for a city, and
 * the automatic Google Place ID linking. Jobs run in the app scope so they continue
 * when the user switches screens.
 */
class CityRepository(
    private val context: Context,
    private val db: AppDatabase,
    private val cityDao: CityDao,
    private val restaurantDao: RestaurantDao,
    private val overpass: OverpassApi,
    private val nominatim: NominatimApi,
    private val placesApi: PlacesApi,
    private val scope: CoroutineScope,
    /** Country lock (#14): cities, searches and maps stay inside this country */
    val countryLock: CountryLock,
) {
    private val prefs = context.getSharedPreferences("city_prefs", Context.MODE_PRIVATE)
    private val selectedId = MutableStateFlow(prefs.getString(KEY_SELECTED, null))

    /** Cities of the user's country only; other countries' cities stay saved but hidden (#14). */
    val cities: Flow<List<City>> = combine(cityDao.observeAll(), countryLock.country) { all, _ ->
        all.filter(::inCountry)
    }

    /** IDs of saved cities outside the user's country, so their restaurants can be hidden too. */
    val hiddenCityIds: Flow<Set<String>> = combine(cityDao.observeAll(), countryLock.country) { all, _ ->
        all.filterNot(::inCountry).map { it.id }.toSet()
    }

    val selectedCity: StateFlow<City?> = combine(selectedId, cities) { id, all ->
        all.firstOrNull { it.id == id }
    }.stateIn(scope, SharingStarted.Eagerly, null)

    private fun inCountry(city: City): Boolean = !countryLock.isOutside(city.countryCode)

    /** Country code for searches; throws when the country is not known yet. */
    private fun requireCountry(): String = countryLock.code ?: throw CountryUnknownException()

    /** True once we have tried to pick a city automatically, so we ask for location only once. */
    var autoDetectTried: Boolean
        get() = prefs.getBoolean(KEY_AUTO_TRIED, false)
        set(value) { prefs.edit().putBoolean(KEY_AUTO_TRIED, value).apply() }

    private val _download = MutableStateFlow(DownloadState())
    val download: StateFlow<DownloadState> = _download.asStateFlow()

    private val _link = MutableStateFlow(LinkProgress())
    val link: StateFlow<LinkProgress> = _link.asStateFlow()

    private var linkJob: Job? = null

    fun observeStats(cityId: String): Flow<CityStats> = restaurantDao.observeCityStats(cityId)
    fun observeAreas(cityId: String): Flow<List<AreaCount>> = restaurantDao.observeAreas(cityId)

    fun select(city: City) {
        prefs.edit().putString(KEY_SELECTED, city.id).apply()
        selectedId.value = city.id
    }

    /** Cities with this name, only in the user's country (#14). */
    suspend fun searchCities(query: String): List<CityCandidate> = nominatim.search(query, requireCountry())

    /** Finds the city at the phone's location (and updates the country). Null if location is unavailable. */
    suspend fun cityAtCurrentLocation(): CityCandidate? {
        val location = LocationHelper.currentLocation(context) ?: return null
        val candidate = nominatim.reverse(location.latitude, location.longitude) ?: return null
        countryLock.setFromLocation(candidate.countryCode, candidate.country)
        return candidate
    }

    /** Searches OpenStreetMap by name, inside the selected city when there is one. */
    suspend fun findRestaurants(query: String): List<FoundPlace> {
        val city = selectedCity.value
        val places = nominatim.searchRestaurants(query, city?.south, city?.west, city?.north, city?.east, requireCountry())
        return places.map { found(city, it, null) }
    }

    /**
     * Restaurants around the phone (OpenStreetMap), nearest first.
     * Returns null when the location is not available.
     */
    suspend fun restaurantsNearMe(): List<FoundPlace>? {
        val location = LocationHelper.currentLocation(context, precise = true) ?: return null
        val radius = when {
            !location.hasAccuracy() -> 300
            else -> location.accuracy.toInt().coerceIn(150, 1_500)
        }
        val city = selectedCity.value
        return overpass.nearby(location.latitude, location.longitude, radius)
            .map {
                found(city, it, Geo.distanceMeters(location.latitude, location.longitude, it.latitude, it.longitude))
            }
            .sortedBy { it.distanceMeters }
            .take(40)
    }

    /**
     * Address of a map point and (if [withNearby]) the OpenStreetMap restaurants within ~60 m of it.
     * Never throws: a failed lookup just leaves that part empty.
     */
    suspend fun lookupPoint(latitude: Double, longitude: Double, withNearby: Boolean): PointInfo {
        val city = selectedCity.value
        val address = runCatching { nominatim.reverseAddress(latitude, longitude) }.getOrNull()
        val nearby = if (!withNearby) emptyList() else runCatching {
            withTimeoutOrNull(30_000) { overpass.nearby(latitude, longitude, 60) }.orEmpty()
        }.getOrDefault(emptyList())
            .map { found(city, it, Geo.distanceMeters(latitude, longitude, it.latitude, it.longitude)) }
            .sortedBy { it.distanceMeters }
        val areaPoint = OsmPlace("", "", latitude, longitude, "", null, null, null, null, null, address?.suburb)
        val area = if (city != null) areaFor(areaPoint, parseAreas(city.areasJson)) else address?.suburb
        val outside = address?.countryCode?.takeIf { countryLock.isOutside(it) }?.let {
            "This place is outside ${countryLock.country.value?.name ?: "your country"}. " +
                "The app works only in your own country."
        }
        if (outside != null) return PointInfo(null, null, emptyList(), outside)
        return PointInfo(address?.text, area, nearby)
    }

    /** The phone's current location (precise if allowed), or null. */
    suspend fun currentLocation(): android.location.Location? = LocationHelper.currentLocation(context, precise = true)

    /** Whether the free Google Place ID lookup can run (a Places key is set). */
    val hasGoogleKey: Boolean get() = placesApi.hasKey

    /**
     * Google Place ID of a restaurant from its name and exact location (IDs only: free).
     * Null when Google has no match within ~250 m.
     */
    suspend fun findGooglePlaceId(name: String, latitude: Double, longitude: Double): String? =
        placesApi.findPlaceId(name, selectedCity.value?.name.orEmpty(), latitude, longitude)

    /** Moves the map: a place or address by name, near the selected city. */
    suspend fun searchMapPlace(query: String): List<PlaceHit> {
        val city = selectedCity.value
        return nominatim.searchPlace(query, city?.south, city?.west, city?.north, city?.east, requireCountry())
    }

    /** The restaurant already saved for this OpenStreetMap place, if any (to avoid duplicates). */
    suspend fun existingRestaurant(cityId: String?, osmId: String): Restaurant? =
        if (cityId == null) null else restaurantDao.osmInCity(cityId).firstOrNull { it.osmId == osmId }

    private fun found(city: City?, p: OsmPlace, distance: Double?): FoundPlace {
        val area = if (city != null) areaFor(p, parseAreas(city.areasJson)) else p.suburbTag
        val address = p.address ?: listOfNotNull(area, city?.name).joinToString(", ")
        return FoundPlace(p, address, area, distance)
    }

    /** Saves (if new) and selects the city; downloads its restaurants the first time. */
    suspend fun addAndSelect(candidate: CityCandidate): City {
        if (countryLock.isOutside(candidate.countryCode)) {
            throw IllegalStateException("${candidate.name} is outside ${countryLock.country.value?.name}. Choose a city in your country.")
        }
        val city = cityDao.get(candidate.id) ?: City(
            id = candidate.id,
            name = candidate.name,
            country = candidate.country,
            countryCode = candidate.countryCode,
            south = candidate.south,
            west = candidate.west,
            north = candidate.north,
            east = candidate.east,
            latitude = candidate.latitude,
            longitude = candidate.longitude,
        ).also { cityDao.insert(it) }
        select(city)
        if (city.downloadedAt == null) download(city)
        return city
    }

    /** Downloads (or refreshes) every restaurant in the city from OpenStreetMap. Reviews are kept. */
    fun download(city: City) {
        if (_download.value.running) return
        _download.value = DownloadState(running = true, message = "Downloading ${city.name} restaurants from OpenStreetMap…")
        scope.launch {
            try {
                val data = overpass.fetch(city.south, city.west, city.north, city.east)
                if (data.places.isEmpty()) {
                    _download.value = DownloadState(error = "No restaurants found on OpenStreetMap for ${city.name}.")
                    return@launch
                }
                val existing = restaurantDao.osmInCity(city.id).associateBy { it.osmId }
                val toInsert = ArrayList<Restaurant>()
                val toUpdate = ArrayList<Restaurant>()
                for (p in data.places) {
                    val area = areaFor(p, data.areas)
                    val address = p.address ?: listOfNotNull(area, city.name).joinToString(", ")
                    val cuisine = p.cuisine ?: kindLabel(p.kind) ?: "Restaurant"
                    val old = existing[p.osmId]
                    if (old == null) {
                        toInsert += Restaurant(
                            name = p.name, cuisine = cuisine, address = address, phone = p.phone.orEmpty(),
                            cityId = city.id, osmId = p.osmId, latitude = p.latitude, longitude = p.longitude,
                            kind = p.kind, area = area, website = p.website, openingHours = p.openingHours,
                        )
                    } else {
                        toUpdate += old.copy(
                            name = p.name, cuisine = cuisine, address = address, phone = p.phone.orEmpty(),
                            latitude = p.latitude, longitude = p.longitude, kind = p.kind, area = area,
                            website = p.website, openingHours = p.openingHours,
                        )
                    }
                }
                val areasJson = JSONArray().apply {
                    data.areas.forEach { put(JSONObject().put("name", it.name).put("lat", it.latitude).put("lon", it.longitude)) }
                }.toString()
                db.withTransaction {
                    restaurantDao.insertAll(toInsert)
                    restaurantDao.updateAll(toUpdate)
                    cityDao.setDownloaded(city.id, areasJson, System.currentTimeMillis())
                }
                _download.value = DownloadState(message = "${data.places.size} restaurants in ${city.name} saved on your phone.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _download.value = DownloadState(error = e.message ?: "Download failed.")
            }
        }
    }

    /** Nearest OSM neighbourhood within 2.5 km, else the mapper's addr:suburb tag. */
    private fun areaFor(p: OsmPlace, areas: List<OsmArea>): String? =
        areas.map { it to Geo.distanceMeters(p.latitude, p.longitude, it.latitude, it.longitude) }
            .filter { it.second <= 2_500 }
            .minByOrNull { it.second }
            ?.first?.name
            ?: p.suburbTag

    /** Looks up the Google Place ID of every restaurant in the city (IDs only; resumable). */
    fun startLinking(city: City) {
        if (linkJob?.isActive == true) return
        linkJob = scope.launch {
            val olderThan = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(365)
            val pending = restaurantDao.pendingForLinking(city.id, olderThan)
            if (pending.isEmpty()) {
                _link.value = LinkProgress(message = "Every restaurant in ${city.name} has already been checked.")
                return@launch
            }
            var matched = 0
            var errorsInRow = 0
            _link.value = LinkProgress(running = true, total = pending.size)
            try {
                for ((index, item) in pending.withIndex()) {
                    val lat = item.latitude ?: continue
                    val lng = item.longitude ?: continue
                    try {
                        val placeId = placesApi.findPlaceId(item.name, city.name, lat, lng)
                        restaurantDao.setGoogle(
                            id = item.id,
                            placeId = placeId,
                            status = if (placeId != null) Restaurant.GOOGLE_LINKED else Restaurant.GOOGLE_NO_MATCH,
                            checkedAt = System.currentTimeMillis(),
                        )
                        if (placeId != null) matched++
                        errorsInRow = 0
                    } catch (e: PlacesApiException) {
                        errorsInRow++
                        val fatal = e.httpCode in 400..403 || e.message?.contains("API key") == true
                        if (fatal || errorsInRow >= 5) {
                            _link.value = LinkProgress(
                                done = index, total = pending.size, matched = matched,
                                message = "Stopped: ${e.message}",
                            )
                            return@launch
                        }
                        if (e.httpCode == 429) delay(5_000)
                    }
                    _link.value = LinkProgress(running = true, done = index + 1, total = pending.size, matched = matched)
                    delay(120)
                }
                _link.value = LinkProgress(
                    done = pending.size, total = pending.size, matched = matched,
                    message = "Finished: $matched of ${pending.size} linked to Google.",
                )
            } finally {
                val current = _link.value
                if (current.running) {
                    _link.value = current.copy(running = false, message = "Paused. Tap \"Link with Google\" to continue.")
                }
            }
        }
    }

    fun stopLinking() { linkJob?.cancel() }

    fun retryNoMatch(city: City) { scope.launch { restaurantDao.resetNoMatch(city.id) } }

    private fun parseAreas(json: String): List<OsmArea> = runCatching {
        val array = JSONArray(json)
        (0 until array.length()).mapNotNull { i ->
            array.optJSONObject(i)?.let { OsmArea(it.optString("name"), it.optDouble("lat"), it.optDouble("lon")) }
        }
    }.getOrDefault(emptyList())

    private companion object {
        const val KEY_SELECTED = "selected_city"
        const val KEY_AUTO_TRIED = "auto_detect_tried"
    }
}
