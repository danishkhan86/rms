package com.example.restaurantreviews.data.places

import com.example.restaurantreviews.data.SavedPlace
import com.example.restaurantreviews.data.SavedPlaceDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PlacesRepository(
    val api: PlacesApi,
    val keyStore: ApiKeyStore,
    private val savedPlaceDao: SavedPlaceDao,
) {
    fun observeSaved(): Flow<List<SavedPlace>> = savedPlaceDao.observeAll()
    fun observeSavedIds(): Flow<Set<String>> = savedPlaceDao.observeAll().map { list -> list.map { it.placeId }.toSet() }

    /** Stores only the Place ID (allowed to be kept indefinitely) and our own area label. */
    suspend fun save(placeId: String, areaName: String) =
        savedPlaceDao.insert(SavedPlace(placeId = placeId, areaName = areaName))

    suspend fun remove(placeId: String) = savedPlaceDao.delete(placeId)
}
