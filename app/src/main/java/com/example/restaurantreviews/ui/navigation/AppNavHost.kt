package com.example.restaurantreviews.ui.navigation

import android.net.Uri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.restaurantreviews.ui.city.CityPickerScreen
import com.example.restaurantreviews.ui.dashboard.DashboardScreen
import com.example.restaurantreviews.ui.detail.RestaurantDetailScreen
import com.example.restaurantreviews.ui.discover.DiscoverScreen
import com.example.restaurantreviews.ui.discover.PlaceDetailScreen
import com.example.restaurantreviews.ui.edit.RestaurantEditScreen
import com.example.restaurantreviews.ui.edit.ReviewEditScreen
import com.example.restaurantreviews.ui.map.MAP_PICK_RESULT
import com.example.restaurantreviews.ui.map.MapPickerScreen
import com.example.restaurantreviews.ui.restaurants.RestaurantListScreen
import com.example.restaurantreviews.ui.settings.SettingsScreen

object Routes {
    const val LIST = "restaurants"
    const val DASHBOARD = "dashboard"
    const val DETAIL = "restaurant/{id}"
    const val EDIT_RESTAURANT = "restaurant_edit?id={id}"
    const val EDIT_REVIEW = "review_edit/{restaurantId}?reviewId={reviewId}"
    const val GOOGLE_SEARCH = "google_search"
    const val PLACE = "place/{placeId}"
    const val CITY = "city"
    const val SETTINGS = "settings"
    const val MAP_PICK = "map_pick?lat={lat}&lng={lng}"

    fun detail(id: Long) = "restaurant/$id"
    fun editRestaurant(id: Long = -1L) = "restaurant_edit?id=$id"
    fun editReview(restaurantId: Long, reviewId: Long = -1L) = "review_edit/$restaurantId?reviewId=$reviewId"
    fun mapPick(latitude: Double? = null, longitude: Double? = null) =
        if (latitude != null && longitude != null) "map_pick?lat=$latitude&lng=$longitude" else "map_pick"
    fun place(placeId: String) = "place/${Uri.encode(placeId)}"
}

enum class TopLevelTab(val route: String, val label: String, val icon: ImageVector) {
    RESTAURANTS(Routes.LIST, "Restaurants", Icons.Filled.Restaurant),
    DASHBOARD(Routes.DASHBOARD, "Dashboard", Icons.Filled.Dashboard),
}

@Composable
fun MainBottomBar(current: TopLevelTab, onSelect: (TopLevelTab) -> Unit) {
    NavigationBar {
        TopLevelTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = tab == current,
                onClick = { if (tab != current) onSelect(tab) },
                icon = { Icon(tab.icon, contentDescription = null) },
                label = { Text(tab.label) },
            )
        }
    }
}

private fun NavHostController.navigateToTab(tab: TopLevelTab) {
    navigate(tab.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun AppNavHost(navController: NavHostController = rememberNavController()) {
    val longArg = { name: String ->
        navArgument(name) { type = NavType.LongType; defaultValue = -1L }
    }

    NavHost(navController = navController, startDestination = Routes.LIST) {
        composable(Routes.LIST) {
            RestaurantListScreen(
                onRestaurantClick = { navController.navigate(Routes.detail(it)) },
                onAddRestaurant = { navController.navigate(Routes.editRestaurant()) },
                onChooseCity = { navController.navigate(Routes.CITY) },
                onGoogleSearch = { navController.navigate(Routes.GOOGLE_SEARCH) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                bottomBar = { MainBottomBar(TopLevelTab.RESTAURANTS) { navController.navigateToTab(it) } },
            )
        }
        composable(Routes.DASHBOARD) {
            DashboardScreen(
                onRestaurantClick = { navController.navigate(Routes.detail(it)) },
                bottomBar = { MainBottomBar(TopLevelTab.DASHBOARD) { navController.navigateToTab(it) } },
            )
        }
        composable(Routes.DETAIL, arguments = listOf(longArg("id"))) {
            RestaurantDetailScreen(
                onBack = { navController.popBackStack() },
                onEditRestaurant = { navController.navigate(Routes.editRestaurant(it)) },
                onAddReview = { navController.navigate(Routes.editReview(it)) },
                onEditReview = { restaurantId, reviewId -> navController.navigate(Routes.editReview(restaurantId, reviewId)) },
                onOpenGoogleDetails = { navController.navigate(Routes.place(it)) },
            )
        }
        composable(Routes.EDIT_RESTAURANT, arguments = listOf(longArg("id"))) { entry ->
            val mapResult by entry.savedStateHandle.getStateFlow<String?>(MAP_PICK_RESULT, null)
                .collectAsStateWithLifecycle()
            RestaurantEditScreen(
                onDone = { navController.popBackStack() },
                onPickOnMap = { lat, lng -> navController.navigate(Routes.mapPick(lat, lng)) },
                mapResult = mapResult,
                onMapResultUsed = { entry.savedStateHandle[MAP_PICK_RESULT] = null },
            )
        }
        composable(
            Routes.MAP_PICK,
            arguments = listOf(
                navArgument("lat") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("lng") { type = NavType.StringType; nullable = true; defaultValue = null },
            ),
        ) {
            MapPickerScreen(
                onBack = { navController.popBackStack() },
                onPicked = { lat, lng ->
                    navController.previousBackStackEntry?.savedStateHandle?.set(MAP_PICK_RESULT, "$lat,$lng")
                    navController.popBackStack()
                },
            )
        }
        composable(Routes.EDIT_REVIEW, arguments = listOf(longArg("restaurantId"), longArg("reviewId"))) {
            ReviewEditScreen(onDone = { navController.popBackStack() })
        }
        composable(Routes.GOOGLE_SEARCH) {
            DiscoverScreen(
                onPlaceClick = { navController.navigate(Routes.place(it)) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.PLACE, arguments = listOf(navArgument("placeId") { type = NavType.StringType })) {
            PlaceDetailScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.CITY) {
            CityPickerScreen(onDone = { navController.popBackStack() })
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(onBack = { navController.popBackStack() })
        }
    }
}
