package com.example.restaurantreviews

import android.app.Application
import com.example.restaurantreviews.data.AppDatabase
import com.example.restaurantreviews.data.ReviewRepository
import com.example.restaurantreviews.data.SampleData
import com.example.restaurantreviews.data.auth.AuthRepository
import com.example.restaurantreviews.data.city.CityRepository
import com.example.restaurantreviews.data.city.CountryLock
import com.example.restaurantreviews.data.city.NominatimApi
import com.example.restaurantreviews.data.city.OverpassApi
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
    lateinit var cityRepository: CityRepository
        private set
    lateinit var authRepository: AuthRepository
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // OpenStreetMap tiles: identify the app (tile usage policy) and keep the tile cache in app storage
        org.osmdroid.config.Configuration.getInstance().apply {
            userAgentValue = NominatimApi.USER_AGENT
            osmdroidBasePath = java.io.File(cacheDir, "osmdroid")
            osmdroidTileCache = java.io.File(cacheDir, "osmdroid/tiles")
        }
        authRepository = AuthRepository(this)
        val db = AppDatabase.build(this)
        repository = ReviewRepository(db.restaurantDao(), db.reviewDao())
        val keyStore = ApiKeyStore(this)
        val placesApi = PlacesApi(this, keyStore)
        placesRepository = PlacesRepository(placesApi, keyStore)
        val nominatim = NominatimApi()
        val countryLock = CountryLock(this, nominatim)
        cityRepository = CityRepository(
            this, db, db.cityDao(), db.restaurantDao(), OverpassApi(), nominatim, placesApi, appScope, countryLock,
        )
        // Country lock (#14): check the country on every start, so travelling switches it
        appScope.launch { runCatching { countryLock.refresh() } }

        val prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
        if (!prefs.getBoolean("seeded", false)) {
            appScope.launch {
                SampleData.seed(repository)
                prefs.edit().putBoolean("seeded", true).apply()
            }
        }
    }
}
