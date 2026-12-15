package com.example.restaurantreviews.ui.search

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.restaurantreviews.data.city.LocationHelper
import com.example.restaurantreviews.ui.AppViewModelProvider
import com.example.restaurantreviews.ui.components.EmptyState
import com.example.restaurantreviews.ui.restaurants.RestaurantCard

/**
 * Two-box search: box 1 is the category (always Restaurants for now), box 2 the location
 * (current location, the city, or one of its areas). Results come from the app's own list.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onRestaurantClick: (Long) -> Unit,
    viewModel: SearchViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val category by viewModel.category.collectAsStateWithLifecycle()
    val location by viewModel.location.collectAsStateWithLifecycle()
    val position by viewModel.position.collectAsStateWithLifecycle()
    val query by viewModel.locationQuery.collectAsStateWithLifecycle()
    val suggestions by viewModel.suggestions.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    var editingLocation by remember { mutableStateOf(false) }
    var categoryMenu by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) viewModel.selectLocation(SearchLocation.Current) else viewModel.locationDenied()
    }
    val choose: (SearchLocation) -> Unit = { loc ->
        editingLocation = false
        focus.clearFocus()
        if (loc == SearchLocation.Current && !LocationHelper.hasPermission(context)) {
            permissionLauncher.launch(LocationHelper.PERMISSIONS)
        } else {
            viewModel.selectLocation(loc)
        }
    }
    LaunchedEffect(Unit) { viewModel.start(LocationHelper.hasPermission(context)) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Search") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            // Box 1: category (only Restaurants today; a list when more categories exist)
            Box(Modifier.padding(horizontal = 16.dp)) {
                OutlinedTextField(
                    value = category.label,
                    onValueChange = {},
                    readOnly = true,
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Filled.Restaurant, null) },
                    trailingIcon = {
                        if (SearchCategory.ALL.size > 1) Icon(Icons.Filled.ArrowDropDown, "Choose category")
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (SearchCategory.ALL.size > 1) {
                    Box(Modifier.matchParentSize().clickable { categoryMenu = true })
                    DropdownMenu(expanded = categoryMenu, onDismissRequest = { categoryMenu = false }) {
                        SearchCategory.ALL.forEach { c ->
                            DropdownMenuItem(text = { Text(c.label) }, onClick = {
                                categoryMenu = false
                                viewModel.selectCategory(c)
                            })
                        }
                    }
                }
            }
            Spacer(Modifier.size(8.dp))
            // Box 2: location
            OutlinedTextField(
                value = if (editingLocation) query else location?.label.orEmpty(),
                onValueChange = viewModel::onLocationQuery,
                singleLine = true,
                placeholder = { Text("Current location, area or city") },
                leadingIcon = {
                    Icon(
                        if (location == SearchLocation.Current && !editingLocation) Icons.Filled.MyLocation else Icons.Filled.LocationOn,
                        null,
                    )
                },
                trailingIcon = {
                    if (editingLocation && query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onLocationQuery("") }) { Icon(Icons.Filled.Clear, "Clear") }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .onFocusChanged { state ->
                        if (state.isFocused) {
                            editingLocation = true
                        } else if (editingLocation) {
                            editingLocation = false
                            viewModel.onLocationQuery("")
                        }
                    },
            )
            Spacer(Modifier.size(8.dp))

            if (editingLocation) {
                LazyColumn(Modifier.fillMaxSize()) {
                    items(suggestions, key = { it.location.toString() }) { s ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { choose(s.location) }
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                        ) {
                            Icon(
                                when (s.location) {
                                    SearchLocation.Current -> Icons.Filled.MyLocation
                                    is SearchLocation.WholeCity -> Icons.Filled.LocationCity
                                    is SearchLocation.Area -> Icons.Filled.LocationOn
                                },
                                null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.width(16.dp))
                            Text(
                                when (val l = s.location) {
                                    is SearchLocation.Area -> l.name
                                    else -> l.label
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                            )
                            s.detail?.let {
                                Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        HorizontalDivider()
                    }
                    if (suggestions.isEmpty()) item {
                        Text(
                            "No matching area. Areas come from the city's downloaded restaurants.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(20.dp),
                        )
                    }
                }
            } else {
                Results(
                    location = location,
                    position = position,
                    results = results,
                    categoryLabel = category.label,
                    onRestaurantClick = onRestaurantClick,
                )
            }
        }
    }
}

@Composable
private fun Results(
    location: SearchLocation?,
    position: MyPosition,
    results: List<SearchResult>,
    categoryLabel: String,
    onRestaurantClick: (Long) -> Unit,
) {
    when {
        location == null -> EmptyState(
            icon = Icons.Filled.LocationOn,
            title = "Choose a location",
            message = "Tap the location box and pick Current location, your city or an area.",
        )
        location == SearchLocation.Current && position == MyPosition.Locating -> Box(
            Modifier.fillMaxWidth().padding(32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Finding your location…")
            }
        }
        location == SearchLocation.Current && position == MyPosition.Unavailable -> EmptyState(
            icon = Icons.Filled.MyLocation,
            title = "Location not available",
            message = "Turn on location (GPS), or choose your city or an area instead.",
        )
        results.isEmpty() -> EmptyState(
            icon = Icons.Filled.Storefront,
            title = "No ${categoryLabel.lowercase()} here",
            message = "Try another area, or add one with + on the Restaurants tab (or Share from Google Maps).",
        )
        else -> LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text(
                    "${results.size} ${categoryLabel.lowercase()}" +
                        if (location == SearchLocation.Current) " near you" else " in ${location.label}",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            items(results, key = { it.item.restaurant.id }) { r ->
                RestaurantCard(r.item, onClick = { onRestaurantClick(r.item.restaurant.id) }, distanceMeters = r.distanceMeters)
            }
        }
    }
}
