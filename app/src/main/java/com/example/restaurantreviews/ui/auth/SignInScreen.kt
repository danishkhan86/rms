package com.example.restaurantreviews.ui.auth

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.restaurantreviews.data.auth.AuthException
import com.example.restaurantreviews.data.auth.AuthRepository
import com.example.restaurantreviews.data.auth.AuthUser
import com.example.restaurantreviews.ui.settings.LegalLinks
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Sign-in, sign-up, password reset and email verification (#15). */
class AuthViewModel(private val auth: AuthRepository) : ViewModel() {
    val user: StateFlow<AuthUser?> = auth.user
    val isConfigured: Boolean get() = auth.isConfigured

    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var info by mutableStateOf<String?>(null)
        private set

    private fun launchAuth(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = null
        info = null
        viewModelScope.launch {
            try {
                block()
            } catch (e: AuthException) {
                error = e.message
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "Something went wrong. Try again."
            } finally {
                busy = false
            }
        }
    }

    fun google(activityContext: Context) = launchAuth { auth.signInWithGoogle(activityContext) }

    fun signIn(email: String, password: String) {
        if (!checkEmail(email)) return
        if (password.isEmpty()) { error = "Type your password."; return }
        launchAuth { auth.signInWithEmail(email, password) }
    }

    fun signUp(name: String, email: String, password: String) {
        if (!checkEmail(email)) return
        if (password.length < 6) { error = "Password must have at least 6 characters."; return }
        launchAuth {
            auth.signUpWithEmail(name, email, password)
            info = "Account created. We sent a verification link to ${email.trim()}."
        }
    }

    fun forgotPassword(email: String) {
        if (!checkEmail(email)) return
        launchAuth {
            auth.sendPasswordReset(email)
            info = "Password reset link sent to ${email.trim()}. Check your inbox (and spam)."
        }
    }

    fun resendVerification() = launchAuth {
        auth.resendVerification()
        info = "Verification email sent again. Check your inbox (and spam)."
    }

    fun checkVerified() = launchAuth {
        auth.refreshUser()
        if (auth.user.value?.needsVerification == true) error = "Not verified yet. Tap the link in the email first."
    }

    fun signOut() = launchAuth { auth.signOut() }

    private fun checkEmail(email: String): Boolean {
        val ok = android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()
        if (!ok) error = "Type a valid email address."
        return ok
    }
}

/** Welcome / sign-in screen shown until the user is signed in. */
@Composable
fun SignInScreen(viewModel: AuthViewModel, onContinueWithoutSetup: () -> Unit) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var signUp by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(24.dp))
            Icon(Icons.Filled.Restaurant, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
            Text("Review Manager", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Sign in to continue",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))

            if (!viewModel.isConfigured) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Sign-in is not set up yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "This version of the app was built without the Firebase settings, so login cannot work yet. " +
                                "The next version will have it once the app owner adds them. Your data is safe on this phone.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        OutlinedButton(onClick = onContinueWithoutSetup) { Text("Continue for now") }
                    }
                }
            } else {
                Button(
                    onClick = { viewModel.google(context) },
                    enabled = !viewModel.busy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.AccountCircle, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Continue with Google")
                }

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(Modifier.weight(1f))
                    Text("  or use email  ", style = MaterialTheme.typography.labelMedium)
                    HorizontalDivider(Modifier.weight(1f))
                }

                if (signUp) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Your name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showPassword) "Hide password" else "Show password",
                            )
                        }
                    },
                    supportingText = if (signUp) {
                        { Text("At least 6 characters") }
                    } else {
                        null
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = { if (signUp) viewModel.signUp(name, email, password) else viewModel.signIn(email, password) },
                    enabled = !viewModel.busy,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (signUp) "Sign up" else "Sign in") }

                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { signUp = !signUp }) {
                        Text(if (signUp) "Have an account? Sign in" else "New here? Sign up")
                    }
                    if (!signUp) {
                        TextButton(onClick = { viewModel.forgotPassword(email) }, enabled = !viewModel.busy) {
                            Text("Forgot password?")
                        }
                    }
                }
            }

            StatusLines(viewModel)

            Spacer(Modifier.height(8.dp))
            Text(
                "By continuing you agree to the Terms of Use and Privacy Policy. " +
                    "Your restaurants and reviews stay on this phone.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Row {
                TextButton(onClick = { uriHandler.openUri(LegalLinks.TERMS_OF_USE) }) { Text("Terms of Use") }
                TextButton(onClick = { uriHandler.openUri(LegalLinks.PRIVACY_POLICY) }) { Text("Privacy Policy") }
            }
        }
    }
}

/** Shown to email users until they tap the link in the verification email. */
@Composable
fun VerifyEmailScreen(viewModel: AuthViewModel, email: String?) {
    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(32.dp))
            Icon(Icons.Filled.MarkEmailRead, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
            Text("Verify your email", style = MaterialTheme.typography.headlineSmall)
            Text(
                "We sent a link to ${email ?: "your email"}. Open it, then come back and tap \"I've verified\".",
                textAlign = TextAlign.Center,
            )
            Button(onClick = viewModel::checkVerified, enabled = !viewModel.busy, modifier = Modifier.fillMaxWidth()) {
                Text("I've verified")
            }
            OutlinedButton(onClick = viewModel::resendVerification, enabled = !viewModel.busy, modifier = Modifier.fillMaxWidth()) {
                Text("Resend email")
            }
            TextButton(onClick = viewModel::signOut, enabled = !viewModel.busy) { Text("Use another account") }
            StatusLines(viewModel)
        }
    }
}

@Composable
private fun StatusLines(viewModel: AuthViewModel) {
    if (viewModel.busy) CircularProgressIndicator(Modifier.size(28.dp))
    viewModel.error?.let {
        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
    }
    viewModel.info?.let {
        Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
    }
}
