package com.example.restaurantreviews

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.restaurantreviews.ui.auth.AuthGate
import com.example.restaurantreviews.ui.navigation.AppNavHost
import com.example.restaurantreviews.ui.theme.RestaurantReviewsTheme
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    /** Text shared to the app (e.g. a place from Google Maps), waiting to open the New restaurant form. */
    private val sharedText = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) readShare(intent)
        setContent {
            RestaurantReviewsTheme {
                AuthGate {
                    // A place shared while signed out waits in sharedText until the app opens (#15)
                    AppNavHost(sharedText = sharedText)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readShare(intent)
    }

    private fun readShare(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        val text = listOfNotNull(
            intent.getStringExtra(Intent.EXTRA_SUBJECT),
            intent.getStringExtra(Intent.EXTRA_TEXT),
        ).joinToString("\n").trim()
        if (text.isNotEmpty()) sharedText.value = text
    }
}
