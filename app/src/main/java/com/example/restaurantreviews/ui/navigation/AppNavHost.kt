package com.example.restaurantreviews.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.TravelExplore
import android.net.Uri
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.restaurantreviews.ui.dashboard.DashboardScreen
import com.example.restaurantreviews.ui.discover.DiscoverScreen
import com.example.restaurantreviews.ui.discover.PlaceDetailScreen
import com.example.restaurantreviews.ui.osm.OsmDetailScreen
import com.example.restaurantreviews.ui.settings.SettingsScreen
import com.example.restaurantreviews.ui.detail.RestaurantDetailScreen
import com.example.restaurantreviews.ui.edit.RestaurantEditScreen
import com.example.restaurantreviews.ui.edit.ReviewEditScreen
import com.example.restaurantreviews.ui.restaurants.RestaurantListScreen

object Routes {
    const val LIST = "restaurants"
    const val DASHBOARD = "dashboard"
    const val DISCOVER = "discover"
    const val PLACE = "place/{placeId}"
    const val SETTINGS = "settings"
    const val OSM = "osm/{osmId}"
    const val DETAIL = "restaurant/{id}"
    const val EDIT_RESTAURANT = "restaurant_edit?id={id}"
    const val EDIT_REVIEW = "review_edit/{restaurantId}?reviewId={reviewId}"

    fun detail(id: Long) = "restaurant/$id"
    fun place(placeId: String) = "place/${Uri.encode(placeId)}"
    fun osm(osmId: String) = "osm/${Uri.encode(osmId)}"
    fun editRestaurant(id: Long = -1L) = "restaurant_edit?id=$id"
    fun editReview(restaurantId: Long, reviewId: Long = -1L) = "review_edit/$restaurantId?reviewId=$reviewId"
}

enum class TopLevelTab(val route: String, val label: String, val icon: ImageVector) {
    RESTAURANTS(Routes.LIST, "Restaurants", Icons.Filled.Restaurant),
    DISCOVER(Routes.DISCOVER, "Discover", Icons.Filled.TravelExplore),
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
                bottomBar = { MainBottomBar(TopLevelTab.RESTAURANTS) { navController.navigateToTab(it) } },
            )
        }
        composable(Routes.DASHBOARD) {
            DashboardScreen(
                onRestaurantClick = { navController.navigate(Routes.detail(it)) },
                bottomBar = { MainBottomBar(TopLevelTab.DASHBOARD) { navController.navigateToTab(it) } },
            )
        }
        composable(Routes.DISCOVER) {
            DiscoverScreen(
                onPlaceClick = { navController.navigate(Routes.place(it)) },
                onOsmRestaurantClick = { navController.navigate(Routes.osm(it)) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                bottomBar = { MainBottomBar(TopLevelTab.DISCOVER) { navController.navigateToTab(it) } },
            )
        }
        composable(Routes.PLACE, arguments = listOf(navArgument("placeId") { type = NavType.StringType })) {
            PlaceDetailScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.OSM, arguments = listOf(navArgument("osmId") { type = NavType.StringType })) {
            OsmDetailScreen(
                onBack = { navController.popBackStack() },
                onOpenGoogleDetails = { navController.navigate(Routes.place(it)) },
                onOpenMyRestaurant = { navController.navigate(Routes.detail(it)) },
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.DETAIL, arguments = listOf(longArg("id"))) {
            RestaurantDetailScreen(
                onBack = { navController.popBackStack() },
                onEditRestaurant = { navController.navigate(Routes.editRestaurant(it)) },
                onAddReview = { navController.navigate(Routes.editReview(it)) },
                onEditReview = { restaurantId, reviewId -> navController.navigate(Routes.editReview(restaurantId, reviewId)) },
            )
        }
        composable(Routes.EDIT_RESTAURANT, arguments = listOf(longArg("id"))) {
            RestaurantEditScreen(onDone = { navController.popBackStack() })
        }
        composable(Routes.EDIT_REVIEW, arguments = listOf(longArg("restaurantId"), longArg("reviewId"))) {
            ReviewEditScreen(onDone = { navController.popBackStack() })
        }
    }
}
