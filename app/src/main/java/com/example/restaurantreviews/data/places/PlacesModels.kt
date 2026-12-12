package com.example.restaurantreviews.data.places

/** A failed Google Places request; [httpCode] is 0 for network errors. */
class PlacesApiException(message: String, val httpCode: Int = 0) : Exception(message)
