package com.example.restaurantreviews.data.osm

import androidx.room.withTransaction
import com.example.restaurantreviews.data.AppDatabase
import com.example.restaurantreviews.data.places.PlacesApi
import com.example.restaurantreviews.data.places.PlacesApiException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

data class DownloadState(val running: Boolean = false, val message: String? = null, val error: String? = null)

data class LinkProgress(
    val running: Boolean = false,
    val done: Int = 0,
    val total: Int = 0,
    val matched: Int = 0,
    val message: String? = null,
)

/**
 * Free Lahore restaurant list from OpenStreetMap, plus an automatic job that looks up
 * the matching Google Place ID for each one (IDs-only requests; no Google content stored).
 * Jobs run in the app scope so they keep going when you switch screens.
 */
class OsmRepository(
    private val db: AppDatabase,
    private val dao: OsmRestaurantDao,
    private val overpass: OverpassApi,
    private val placesApi: PlacesApi,
    private val scope: CoroutineScope,
) {
    private val _download = MutableStateFlow(DownloadState())
    val download: StateFlow<DownloadState> = _download.asStateFlow()

    private val _link = MutableStateFlow(LinkProgress())
    val link: StateFlow<LinkProgress> = _link.asStateFlow()

    private var linkJob: Job? = null

    fun observeAll(): Flow<List<OsmRestaurant>> = dao.observeAll()
    fun observe(osmId: String): Flow<OsmRestaurant?> = dao.observe(osmId)
    fun observeStats(): Flow<OsmStats> = dao.observeStats()

    /** Downloads (or refreshes) all Lahore restaurants, keeping Place IDs already found. */
    fun downloadLahore() {
        if (_download.value.running) return
        _download.value = DownloadState(running = true, message = "Downloading Lahore restaurants from OpenStreetMap…")
        scope.launch {
            try {
                val fresh = overpass.fetchLahore()
                val existing = dao.getAll().associateBy { it.osmId }
                val merged = fresh.map { item ->
                    existing[item.osmId]?.let { old ->
                        item.copy(
                            googlePlaceId = old.googlePlaceId,
                            googleStatus = old.googleStatus,
                            googleCheckedAt = old.googleCheckedAt,
                        )
                    } ?: item
                }
                if (merged.isEmpty()) {
                    _download.value = DownloadState(error = "OpenStreetMap returned no restaurants. Try again later.")
                    return@launch
                }
                db.withTransaction {
                    dao.deleteAll()
                    dao.insertAll(merged)
                }
                _download.value = DownloadState(message = "${merged.size} restaurants saved on your phone.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _download.value = DownloadState(error = e.message ?: "Download failed.")
            }
        }
    }

    /** Looks up Google Place IDs for every restaurant not checked yet (resumable). */
    fun startLinking() {
        if (linkJob?.isActive == true) return
        linkJob = scope.launch {
            val olderThan = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(365)
            val pending = dao.pendingForLinking(olderThan)
            if (pending.isEmpty()) {
                _link.value = LinkProgress(message = "Every restaurant has already been checked.")
                return@launch
            }
            var matched = 0
            var errorsInRow = 0
            _link.value = LinkProgress(running = true, total = pending.size)
            try {
                for ((index, item) in pending.withIndex()) {
                    try {
                        val placeId = placesApi.findPlaceId(item.name, item.latitude, item.longitude)
                        dao.setGoogle(
                            osmId = item.osmId,
                            placeId = placeId,
                            status = if (placeId != null) OsmRestaurant.GOOGLE_LINKED else OsmRestaurant.GOOGLE_NO_MATCH,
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
                if (current.running) _link.value = current.copy(running = false, message = "Paused. Tap \"Link with Google\" to continue.")
            }
        }
    }

    fun stopLinking() { linkJob?.cancel() }

    /** Lets "no match" restaurants be tried again on the next linking run. */
    fun retryNoMatch() { scope.launch { dao.resetNoMatch() } }
}
