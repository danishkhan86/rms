package com.example.restaurantreviews.ui.city

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.restaurantreviews.data.City
import com.example.restaurantreviews.data.city.CityCandidate
import com.example.restaurantreviews.data.city.CityRepository
import com.example.restaurantreviews.data.city.Country
import com.example.restaurantreviews.data.city.CountryUnknownException
import com.example.restaurantreviews.data.city.LocationHelper
import com.example.restaurantreviews.ui.AppViewModelProvider
import com.example.restaurantreviews.ui.components.formatDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CityPickerViewModel(private val repository: CityRepository) : ViewModel() {
    val cities: StateFlow<List<City>> = repository.cities
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val selected: StateFlow<City?> = repository.selectedCity
    /** Country lock (#14): only cities of this country can be chosen */
    val country: StateFlow<Country?> = repository.countryLock.country

    var query by mutableStateOf("")
    var results by mutableStateOf<List<CityCandidate>>(emptyList())
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    fun search() {
        if (query.isBlank() || busy) return
        busy = true
        error = null
        viewModelScope.launch {
            try {
                results = repository.searchCities(query)
                if (results.isEmpty()) {
                    error = "No city called \"$query\" found in ${country.value?.name ?: "your country"}. Check the spelling."
                }
            } catch (e: CountryUnknownException) {
                error = e.message
            } catch (e: Exception) {
                error = "Search failed: ${e.message}"
            } finally {
                busy = false
            }
        }
    }

    fun choose(candidate: CityCandidate, onDone: () -> Unit) {
        busy = true
        viewModelScope.launch {
            try {
                repository.addAndSelect(candidate)
                onDone()
            } catch (e: Exception) {
                error = e.message
            } finally {
                busy = false
            }
        }
    }

    fun useLocation(onDone: () -> Unit) {
        busy = true
        error = null
        viewModelScope.launch {
            try {
                val candidate = repository.cityAtCurrentLocation()
                if (candidate == null) {
                    error = "Could not get your location. Turn on Location and try again."
                } else {
                    repository.addAndSelect(candidate)
                    onDone()
                }
            } catch (e: Exception) {
                error = "Could not find your city: ${e.message}"
            } finally {
                busy = false
            }
        }
    }

    fun locationDenied() { error = "Location permission denied. Search for your city by name." }

    fun select(city: City) = repository.select(city)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CityPickerScreen(
    onDone: () -> Unit,
    viewModel: CityPickerViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val cities by viewModel.cities.collectAsStateWithLifecycle()
    val selected by viewModel.selected.collectAsStateWithLifecycle()
    val country by viewModel.country.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.useLocation(onDone) else viewModel.locationDenied()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Choose city") },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text(
                    country?.let { "Country: ${it.name} (${it.sourceLabel})" } ?: "Country: not detected",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "The app works only in your own country. It changes by itself when you travel.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            item {
                Button(
                    onClick = {
                        if (LocationHelper.hasPermission(context)) viewModel.useLocation(onDone)
                        else permissionLauncher.launch(LocationHelper.PERMISSION)
                    },
                    enabled = !viewModel.busy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.MyLocation, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Use my current location")
                }
            }
            item {
                Text(
                    country?.let { "Or search a city in ${it.name}" }
                        ?: "Your country is not known yet: turn on Location and tap the button above.",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = viewModel.query,
                        onValueChange = { viewModel.query = it },
                        placeholder = { Text("City name") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { viewModel.search() }),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = viewModel::search, enabled = !viewModel.busy && country != null) {
                        Icon(Icons.Filled.Search, contentDescription = "Search")
                    }
                }
            }
            if (viewModel.busy) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Please wait…")
                    }
                }
            }
            viewModel.error?.let { message ->
                item { Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
            items(viewModel.results, key = { "r" + it.id }) { c ->
                ListItem(
                    headlineContent = { Text(c.name) },
                    supportingContent = { Text(c.description, maxLines = 2) },
                    leadingContent = { Icon(Icons.Filled.LocationCity, null) },
                    modifier = Modifier.clickable { viewModel.choose(c, onDone) },
                )
                HorizontalDivider()
            }
            if (cities.isNotEmpty()) {
                item {
                    Text(
                        "Your cities",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 16.dp),
                    )
                }
                items(cities, key = { "c" + it.id }) { city ->
                    ListItem(
                        headlineContent = { Text(city.label) },
                        supportingContent = {
                            Text(city.downloadedAt?.let { "Downloaded ${formatDate(it)}" } ?: "Not downloaded yet")
                        },
                        leadingContent = {
                            if (city.id == selected?.id) Icon(Icons.Filled.CheckCircle, "Selected", tint = MaterialTheme.colorScheme.primary)
                            else Icon(Icons.Filled.LocationCity, null)
                        },
                        modifier = Modifier.clickable {
                            viewModel.select(city)
                            onDone()
                        },
                    )
                }
            }
            item {
                Text(
                    "City search by OpenStreetMap Nominatim · © OpenStreetMap contributors",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
        }
    }
}
