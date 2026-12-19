package com.example.restaurantreviews.ui.settings

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import com.example.restaurantreviews.data.auth.AuthRepository
import com.example.restaurantreviews.data.auth.AuthUser
import com.example.restaurantreviews.data.city.Country
import kotlinx.coroutines.launch
import com.example.restaurantreviews.data.city.CountryLock
import com.example.restaurantreviews.data.places.AppSignature
import kotlinx.coroutines.flow.StateFlow
import com.example.restaurantreviews.data.places.PlacesRepository
import com.example.restaurantreviews.ui.AppViewModelProvider

object LegalLinks {
    const val PRIVACY_POLICY = "https://github.com/danishkhan86/rms/blob/main/docs/privacy-policy.md"
    const val TERMS_OF_USE = "https://github.com/danishkhan86/rms/blob/main/docs/terms-of-use.md"
    const val GOOGLE_MAPS_TERMS = "https://maps.google.com/help/terms_maps/"
    const val GOOGLE_PRIVACY = "https://policies.google.com/privacy"
}

class SettingsViewModel(
    application: Application,
    private val places: PlacesRepository,
    countryLock: CountryLock,
    private val auth: AuthRepository,
) : ViewModel() {
    /** Signed-in account (#15) */
    val user: StateFlow<AuthUser?> = auth.user
    var accountBusy by mutableStateOf(false)
        private set
    var accountMessage by mutableStateOf<String?>(null)
        private set

    fun signOut() = account { auth.signOut() }
    fun deleteAccount() = account { auth.deleteAccount() }

    private fun account(block: suspend () -> Unit) {
        if (accountBusy) return
        accountBusy = true
        accountMessage = null
        viewModelScope.launch {
            try {
                block()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                accountMessage = e.message
            } finally {
                accountBusy = false
            }
        }
    }

    /** Country lock (#14): read-only */
    val country: StateFlow<Country?> = countryLock.country
    val packageName: String = application.packageName
    val certSha1: String = AppSignature.sha1(application, ":")
    val savedKey: String get() = places.keyStore.userKey
    val hasBuiltInKey: Boolean get() = places.keyStore.hasBuiltInKey
    fun saveKey(value: String) = places.keyStore.save(value)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val uriHandler = LocalUriHandler.current
    val country by viewModel.country.collectAsStateWithLifecycle()
    val user by viewModel.user.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete your account?") },
            text = {
                Text(
                    "Your login account is deleted for good and you are signed out. " +
                        "The restaurants and reviews on this phone are not deleted.",
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; viewModel.deleteAccount() }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
    var key by rememberSaveable { mutableStateOf(viewModel.savedKey) }
    var showKey by remember { mutableStateOf(false) }
    var savedMessage by remember { mutableStateOf<String?>(null) }
    val message = savedMessage
    val supporting: (@Composable () -> Unit)? = if (message != null) {
        { Text(message) }
    } else {
        null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            user?.let { me ->
                Text("Account", style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (me.photoUrl != null) {
                        AsyncImage(
                            model = me.photoUrl,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp).clip(CircleShape),
                        )
                    } else {
                        Icon(Icons.Filled.AccountCircle, null, Modifier.size(48.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        me.name?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
                        me.email?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                        Text(
                            "Signed in with ${me.methodLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = viewModel::signOut, enabled = !viewModel.accountBusy) { Text("Sign out") }
                    TextButton(onClick = { confirmDelete = true }, enabled = !viewModel.accountBusy) {
                        Text("Delete my account", color = MaterialTheme.colorScheme.error)
                    }
                }
                viewModel.accountMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                HorizontalDivider()
            }
            Text("Country", style = MaterialTheme.typography.titleMedium)
            Text(
                country?.let { "${it.name} (${it.sourceLabel})" } ?: "Not detected yet. Turn on Location.",
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                "The app shows cities and restaurants only in this country. It is detected automatically and " +
                    "changes by itself when you travel; it cannot be changed by hand.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider()
            Text("Google Places API key", style = MaterialTheme.typography.titleMedium)
            Text(
                "Used only for \"Link with Google\": it finds each restaurant's Google Place ID, a free lookup " +
                    "(IDs only, no charge). Create one in Google Cloud Console with \"Places API (New)\" enabled. " +
                    "The key is stored only on this phone." +
                    if (viewModel.hasBuiltInKey) " A built-in key is used when this field is empty." else "",
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedTextField(
                value = key,
                onValueChange = { key = it; savedMessage = null },
                label = { Text("API key") },
                singleLine = true,
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showKey = !showKey }) {
                        Icon(
                            if (showKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (showKey) "Hide key" else "Show key",
                        )
                    }
                },
                supportingText = supporting,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(onClick = {
                viewModel.saveKey(key)
                savedMessage = if (key.isBlank()) "Key removed." else "Key saved."
            }) { Text("Save key") }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Restrict your key (recommended)", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "In Google Cloud Console → Credentials → your key: choose \"Android apps\" and add:",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text("Package name: ${viewModel.packageName}", style = MaterialTheme.typography.bodySmall)
                    Text("SHA-1: ${viewModel.certSha1}", style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Then under API restrictions allow only \"Places API (New)\".",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            HorizontalDivider()
            Text("Legal", style = MaterialTheme.typography.titleMedium)
            LegalItem("Privacy Policy") { uriHandler.openUri(LegalLinks.PRIVACY_POLICY) }
            LegalItem("Terms of Use") { uriHandler.openUri(LegalLinks.TERMS_OF_USE) }
            LegalItem("Google Maps Terms of Service") { uriHandler.openUri(LegalLinks.GOOGLE_MAPS_TERMS) }
            LegalItem("Google Privacy Policy") { uriHandler.openUri(LegalLinks.GOOGLE_PRIVACY) }
            Text(
                "\"Link with Google\" and \"Open in Google Maps\" use Google Maps. By using them you agree to the " +
                    "Google Maps Terms of Service. Only Google Place IDs are saved on your device; the app does not " +
                    "load or store names, ratings, reviews or photos from Google.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onBack) { Text("Done") }
        }
    }
}

@Composable
private fun LegalItem(title: String, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title, color = MaterialTheme.colorScheme.primary) },
        modifier = Modifier.clickable(onClick = onClick),
    )
}
