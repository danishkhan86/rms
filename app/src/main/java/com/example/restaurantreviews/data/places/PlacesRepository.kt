package com.example.restaurantreviews.data.places

/** The Places key and the free IDs-only client (used by "Link with Google"). */
class PlacesRepository(
    val api: PlacesApi,
    val keyStore: ApiKeyStore,
)
