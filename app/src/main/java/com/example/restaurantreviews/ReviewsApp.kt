package com.example.restaurantreviews

import android.app.Application
import com.example.restaurantreviews.data.AppDatabase
import com.example.restaurantreviews.data.ReviewRepository
import com.example.restaurantreviews.data.SampleData
import com.example.restaurantreviews.data.osm.OsmRepository
import com.example.restaurantreviews.data.osm.OverpassApi
import com.example.restaurantreviews.data.places.ApiKeyStore
import com.example.restaurantreviews.data.places.PlacesApi
import com.example.restaurantreviews.data.places.PlacesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Application class; holds the single repository instance (simple manual DI). */
class ReviewsApp : Application() {
    lateinit var repository: ReviewRepository
        private set
    lateinit var placesRepository: PlacesRepository
        private set
    lateinit var osmRepository: OsmRepository
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.build(this)
        repository = ReviewRepository(db.restaurantDao(), db.reviewDao())
        val keyStore = ApiKeyStore(this)
        val placesApi = PlacesApi(this, keyStore)
        placesRepository = PlacesRepository(placesApi, keyStore, db.savedPlaceDao())
        osmRepository = OsmRepository(db, db.osmRestaurantDao(), OverpassApi(), placesApi, appScope)

        val prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
        if (!prefs.getBoolean("seeded", false)) {
            appScope.launch {
                SampleData.seed(repository)
                prefs.edit().putBoolean("seeded", true).apply()
            }
        }
    }
}
