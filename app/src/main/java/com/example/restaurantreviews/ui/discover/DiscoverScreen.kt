package com.example.restaurantreviews.ui.discover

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.restaurantreviews.data.places.LahoreAreas
import com.example.restaurantreviews.data.places.PlaceSummary
import com.example.restaurantreviews.ui.AppViewModelProvider
import com.example.restaurantreviews.ui.components.EmptyState
import com.example.restaurantreviews.ui.components.RatingStars
import com.example.restaurantreviews.ui.components.formatRating
import com.example.restaurantreviews.ui.osm.OsmListTab

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(
    onPlaceClick: (String) -> Unit,
    onOsmRestaurantClick: (String) -> Unit,
    onOpenSettings: () -> Unit,
    bottomBar: @Composable () -> Unit,
    viewModel: DiscoverViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val hasKey by viewModel.hasKey.collectAsStateWithLifecycle()
    val saved by viewModel.saved.collectAsStateWithLifecycle()
    val savedIds by viewModel.savedIds.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Discover Lahore") },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                },
            )
        },
        bottomBar = bottomBar,
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Lahore (Free)") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Google") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Saved (${saved.size})") })
            }
            if (!hasKey && tab != 0) {
                MissingKeyCard(onOpenSettings)
            }
            when (tab) {
                0 -> OsmListTab(onRestaurantClick = onOsmRestaurantClick, onOpenSettings = onOpenSettings)
                1 -> SearchTab(viewModel, savedIds, enabled = hasKey, onPlaceClick = onPlaceClick)
                else -> SavedTab(viewModel, saved.map { it.placeId to it.areaName }, onPlaceClick)
            }
        }
    }
}

@Composable
private fun MissingKeyCard(onOpenSettings: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Key, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Google Places API key needed", style = MaterialTheme.typography.titleSmall)
            }
            Text(
                "Searching Google Maps needs your own API key. Add it once in Settings.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(onClick = onOpenSettings) { Text("Open Settings") }
        }
    }
}

@Composable
private fun SearchTab(
    viewModel: DiscoverViewModel,
    savedIds: Set<String>,
    enabled: Boolean,
    onPlaceClick: (String) -> Unit,
) {
    val state = viewModel.state
    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text(
                "Area",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(start = 16.dp, top = 12.dp),
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(LahoreAreas.all) { area ->
                    FilterChip(
                        selected = area == state.area,
                        onClick = { viewModel.selectArea(area) },
                        label = { Text(area.name) },
                    )
                }
            }
            Row(
                Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SearchMode.entries.forEach { mode ->
                    FilterChip(
                        selected = mode == state.mode,
                        onClick = { viewModel.selectMode(mode) },
                        label = { Text(mode.label) },
                    )
                }
            }
            Text(
                if (state.mode == SearchMode.TEXT) "Query: \"${state.area.textQuery}\" (up to 60 results)"
                else "Restaurants within ${(state.area.radiusMeters / 1000).let { "%.1f".format(it) }} km of ${state.area.name} centre (max 20)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            Row(
                Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(onClick = viewModel::search, enabled = enabled && !state.isLoading) {
                    Text("Search ${state.area.name}")
                }
                OutlinedButton(onClick = viewModel::scanAllAreas, enabled = enabled && !state.isLoading) {
                    Text("Scan all areas")
                }
            }
        }

        state.error?.let { message ->
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                ) {
                    Row(Modifier.padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(message, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        TextButton(onClick = viewModel::dismissError) { Text("OK") }
                    }
                }
            }
        }

        if (state.isLoading) {
            item {
                Row(
                    Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(Modifier.size(24.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(state.scanProgress ?: "Searching…")
                }
            }
        }

        state.resultsLabel?.let { label ->
            if (!state.isLoading || state.results.isNotEmpty()) item {
                Text(
                    "$label · ${state.results.size} results",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
        }

        if (!state.isLoading && state.resultsLabel == null) {
            item {
                EmptyState(
                    icon = Icons.Filled.TravelExplore,
                    title = "Find restaurants in Lahore",
                    message = "Pick an area and search, or scan all areas at once. Save places to keep them in your list.",
                )
            }
        }

        items(state.results, key = { it.id }) { place ->
            PlaceCard(
                place = place,
                areaName = state.areaOf[place.id],
                isSaved = place.id in savedIds,
                onClick = { onPlaceClick(place.id) },
                onToggleSave = { viewModel.toggleSave(place) },
            )
        }

        if (state.nextPageToken != null) {
            item {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (state.isLoadingMore) CircularProgressIndicator(Modifier.padding(8.dp))
                    else OutlinedButton(onClick = viewModel::loadMore) { Text("Load more") }
                }
            }
        }

        if (state.results.isNotEmpty()) {
            item { GoogleMapsAttribution(Modifier.padding(horizontal = 16.dp)) }
        }
    }
}

@Composable
private fun SavedTab(
    viewModel: DiscoverViewModel,
    saved: List<Pair<String, String>>,
    onPlaceClick: (String) -> Unit,
) {
    LaunchedEffect(saved) { viewModel.loadSavedSummaries(saved.map { it.first }) }

    if (saved.isEmpty()) {
        EmptyState(
            icon = Icons.Filled.BookmarkBorder,
            title = "No saved places",
            message = "Tap the bookmark on a search result to save it. Only its Google Place ID is stored; details are loaded fresh each time.",
        )
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(saved, key = { it.first }) { (placeId, areaName) ->
            when (val summary = viewModel.savedSummaries[placeId]) {
                is SavedSummary.Loaded -> PlaceCard(
                    place = summary.place,
                    areaName = areaName,
                    isSaved = true,
                    onClick = { onPlaceClick(placeId) },
                    onToggleSave = { viewModel.removeSaved(placeId) },
                )
                else -> Card(
                    onClick = { onPlaceClick(placeId) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (summary is SavedSummary.Failed) "Could not load details" else "Loading…",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                (summary as? SavedSummary.Failed)?.message ?: areaName,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = { viewModel.removeSaved(placeId) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Remove")
                        }
                    }
                }
            }
        }
        item { GoogleMapsAttribution(Modifier.padding(horizontal = 16.dp)) }
    }
}

@Composable
private fun PlaceCard(
    place: PlaceSummary,
    areaName: String?,
    isSaved: Boolean,
    onClick: () -> Unit,
    onToggleSave: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(place.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    place.address,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (place.rating != null) {
                        RatingStars(place.rating, starSize = 14.dp)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "${formatRating(place.rating)} (${place.ratingCount})",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    } else {
                        Text("No rating", style = MaterialTheme.typography.labelMedium)
                    }
                    val extra = listOfNotNull(place.priceLevel, areaName).joinToString(" · ")
                    if (extra.isNotEmpty()) {
                        Text(
                            "  ·  $extra",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            IconButton(onClick = onToggleSave) {
                Icon(
                    if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    contentDescription = if (isSaved) "Remove from saved" else "Save place",
                    tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Required text attribution when Google Maps content is shown without a Google map. */
@Composable
fun GoogleMapsAttribution(modifier: Modifier = Modifier) {
    Text(
        "Google Maps",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(vertical = 8.dp),
    )
}
