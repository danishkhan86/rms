package com.example.restaurantreviews.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.restaurantreviews.ReviewsApp
import com.example.restaurantreviews.data.ReviewRepository
import com.example.restaurantreviews.ui.dashboard.DashboardViewModel
import com.example.restaurantreviews.ui.detail.RestaurantDetailViewModel
import com.example.restaurantreviews.ui.edit.RestaurantEditViewModel
import com.example.restaurantreviews.ui.edit.ReviewEditViewModel
import com.example.restaurantreviews.ui.restaurants.RestaurantListViewModel

/** Creates every ViewModel with the repository (and nav arguments via SavedStateHandle). */
object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer { RestaurantListViewModel(repository()) }
        initializer { DashboardViewModel(repository()) }
        initializer { RestaurantDetailViewModel(createSavedStateHandle(), repository()) }
        initializer { RestaurantEditViewModel(createSavedStateHandle(), repository()) }
        initializer { ReviewEditViewModel(createSavedStateHandle(), repository()) }
    }
}

private fun CreationExtras.repository(): ReviewRepository = (this[APPLICATION_KEY] as ReviewsApp).repository

/** Reads a Long navigation argument; -1 means "not provided". */
internal fun SavedStateHandle.longArg(key: String): Long = get<Long>(key) ?: -1L
