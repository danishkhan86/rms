package com.example.restaurantreviews.ui.discover

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.restaurantreviews.data.places.PlaceDetails
import com.example.restaurantreviews.data.places.PlacesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PlaceDetailUiState(
    val isLoading: Boolean = true,
    val details: PlaceDetails? = null,
    val error: String? = null,
)

class PlaceDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: PlacesRepository,
) : ViewModel() {
    val placeId: String = savedStateHandle.get<String>("placeId").orEmpty()

    var state by mutableStateOf(PlaceDetailUiState())
        private set

    val isSaved: StateFlow<Boolean> = repository.observeSavedIds()
        .map { placeId in it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    init { load() }

    /** Always asks Google for fresh details; nothing here is written to the database. */
    fun load() {
        state = PlaceDetailUiState(isLoading = true)
        viewModelScope.launch {
            state = try {
                PlaceDetailUiState(isLoading = false, details = repository.api.details(placeId))
            } catch (e: Exception) {
                PlaceDetailUiState(isLoading = false, error = e.message ?: "Could not load this place.")
            }
        }
    }

    fun toggleSave() {
        viewModelScope.launch {
            if (isSaved.value) repository.remove(placeId) else repository.save(placeId, "Saved")
        }
    }

    fun photoUrl(photoName: String): String = repository.api.photoUrl(photoName)
    fun authHeaders(): Map<String, String> = repository.api.authHeaders()
}
