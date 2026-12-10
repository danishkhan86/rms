package com.example.restaurantreviews

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.restaurantreviews.ui.navigation.AppNavHost
import com.example.restaurantreviews.ui.theme.RestaurantReviewsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RestaurantReviewsTheme {
                AppNavHost()
            }
        }
    }
}
