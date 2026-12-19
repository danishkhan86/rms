package com.example.restaurantreviews.ui.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.restaurantreviews.ui.AppViewModelProvider

/** Login is required (#15): shows the app only to a signed-in (and, for email, verified) user. */
@Composable
fun AuthGate(content: @Composable () -> Unit) {
    val viewModel: AuthViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val user by viewModel.user.collectAsStateWithLifecycle()
    // Only for APKs built without the Firebase config, so nobody is locked out of their data
    var skipped by rememberSaveable { mutableStateOf(false) }
    val current = user
    when {
        !viewModel.isConfigured && skipped -> content()
        current == null -> SignInScreen(viewModel, onContinueWithoutSetup = { skipped = true })
        current.needsVerification -> VerifyEmailScreen(viewModel, current.email)
        else -> content()
    }
}
