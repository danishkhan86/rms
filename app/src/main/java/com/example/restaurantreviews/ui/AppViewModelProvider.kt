package com.example.restaurantreviews.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.restaurantreviews.ReviewsApp
import com.example.restaurantreviews.data.ReviewRepository
import com.example.restaurantreviews.data.places.PlacesRepository
import com.example.restaurantreviews.ui.auth.AuthViewModel
import com.example.restaurantreviews.ui.dashboard.DashboardViewModel
import com.example.restaurantreviews.ui.city.CityPickerViewModel
import com.example.restaurantreviews.ui.settings.SettingsViewModel
import com.example.restaurantreviews.ui.detail.RestaurantDetailViewModel
import com.example.restaurantreviews.ui.edit.RestaurantEditViewModel
import com.example.restaurantreviews.ui.map.MapPickerViewModel
import com.example.restaurantreviews.ui.search.SearchViewModel
import com.example.restaurantreviews.ui.edit.ReviewEditViewModel
import com.example.restaurantreviews.ui.restaurants.RestaurantListViewModel

/** Creates every ViewModel with the repository (and nav arguments via SavedStateHandle). */
object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer { RestaurantListViewModel(repository(), app().cityRepository, placesRepository().keyStore) }
        initializer { DashboardViewModel(repository()) }
        initializer { RestaurantDetailViewModel(createSavedStateHandle(), repository()) }
        initializer { RestaurantEditViewModel(createSavedStateHandle(), repository(), app().cityRepository) }
        initializer { ReviewEditViewModel(createSavedStateHandle(), repository(), app().authRepository) }
        initializer { SettingsViewModel(app(), placesRepository(), app().cityRepository.countryLock, app().authRepository) }
        initializer { AuthViewModel(app().authRepository) }
        initializer { CityPickerViewModel(app().cityRepository) }
        initializer { SearchViewModel(repository(), app().cityRepository) }
        initializer { MapPickerViewModel(createSavedStateHandle(), app().cityRepository) }
    }
}

private fun CreationExtras.app(): ReviewsApp = this[APPLICATION_KEY] as ReviewsApp
private fun CreationExtras.repository(): ReviewRepository = app().repository
private fun CreationExtras.placesRepository(): PlacesRepository = app().placesRepository

/** Reads a Long navigation argument; -1 means "not provided". */
internal fun SavedStateHandle.longArg(key: String): Long = get<Long>(key) ?: -1L
