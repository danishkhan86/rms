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
import com.example.restaurantreviews.ui.longArg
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

class RestaurantEditViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: ReviewRepository,
) : ViewModel() {
    private val id = savedStateHandle.longArg("id")
    val isEditing = id > 0
    private var original: Restaurant? = null

    var form by mutableStateOf(RestaurantForm())
        private set
    var showErrors by mutableStateOf(false)
        private set

    init {
        if (isEditing) viewModelScope.launch {
            repository.getRestaurant(id)?.let {
                original = it
                form = RestaurantForm(it.name, it.cuisine, it.address, it.phone, it.priceLevel)
            }
        }
    }

    fun update(newForm: RestaurantForm) { form = newForm }

    fun save(onSaved: () -> Unit) {
        if (!form.isValid) { showErrors = true; return }
        viewModelScope.launch {
            val base = original ?: Restaurant(name = "", cuisine = "", address = "")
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
