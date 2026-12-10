package com.example.restaurantreviews.ui.osm

import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.restaurantreviews.data.osm.OsmRestaurant
import com.example.restaurantreviews.ui.AppViewModelProvider
import com.example.restaurantreviews.ui.components.EmptyState
import com.example.restaurantreviews.ui.components.formatDate

const val OSM_COPYRIGHT_URL = "https://www.openstreetmap.org/copyright"

/** Free Google Maps link (Maps URLs need no API key). Uses the Place ID when we have one. */
fun googleMapsUrl(r: OsmRestaurant): String =
    if (r.googlePlaceId != null) {
        "https://www.google.com/maps/search/?api=1&query=${Uri.encode(r.name)}&query_place_id=${Uri.encode(r.googlePlaceId)}"
    } else {
        "https://www.google.com/maps/search/?api=1&query=${r.latitude},${r.longitude}"
    }

@Composable
fun OsmAttribution(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    Text(
        "© OpenStreetMap contributors",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .clickable { uriHandler.openUri(OSM_COPYRIGHT_URL) }
            .padding(vertical = 8.dp),
    )
}

/** Content of the "Lahore (Free)" tab inside Discover. */
@Composable
fun OsmListTab(
    onRestaurantClick: (String) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: OsmListViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val download by viewModel.download.collectAsStateWithLifecycle()
    val link by viewModel.link.collectAsStateWithLifecycle()
    val hasKey by viewModel.hasKey.collectAsStateWithLifecycle()

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Card(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Lahore restaurants (free, offline)", style = MaterialTheme.typography.titleSmall)
                    Text(
                        if (stats.total == 0) "Nothing downloaded yet. Download once; it is saved on your phone."
                        else "${stats.total} saved · ${stats.linked ?: 0} linked to Google" +
                            ((stats.noMatch ?: 0).takeIf { it > 0 }?.let { " · $it no match" } ?: "") +
                            (stats.lastUpdated?.let { " · updated ${formatDate(it)}" } ?: ""),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = viewModel::downloadLahore, enabled = !download.running) {
                            Icon(Icons.Filled.CloudDownload, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (stats.total == 0) "Download" else "Update")
                        }
                        if (link.running) {
                            OutlinedButton(onClick = viewModel::stopLinking) { Text("Pause linking") }
                        } else {
                            OutlinedButton(
                                onClick = { if (hasKey) viewModel.startLinking() else onOpenSettings() },
                                enabled = stats.total > 0,
                            ) {
                                Icon(Icons.Filled.Link, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Link with Google")
                            }
                        }
                    }
                    if (download.running) {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                    (download.error ?: download.message)?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (download.error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (link.running || link.total > 0) {
                        if (link.total > 0) {
                            LinearProgressIndicator(
                                progress = { link.done.toFloat() / link.total },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Text(
                            "Google Place IDs: ${link.done}/${link.total} checked · ${link.matched} found",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    link.message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    if (!hasKey && stats.total > 0) {
                        Text(
                            "\"Link with Google\" needs your API key (Settings). Only Place IDs are saved.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (!link.running && (stats.noMatch ?: 0) > 0) {
                        TextButton(onClick = viewModel::retryNoMatch) { Text("Retry the ${stats.noMatch} with no match") }
                    }
                }
            }
        }

        if (stats.total > 0) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = viewModel::onQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    placeholder = { Text("Search name, cuisine or address") },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { viewModel.onQueryChange("") }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(selected = state.area == null, onClick = { viewModel.selectArea(null) }, label = { Text("All areas") })
                    }
                    items(viewModel.areas) { area ->
                        FilterChip(
                            selected = state.area == area,
                            onClick = { viewModel.selectArea(area) },
                            label = { Text(area) },
                        )
                    }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(KindFilter.entries) { k ->
                        FilterChip(selected = state.kind == k, onClick = { viewModel.selectKind(k) }, label = { Text(k.label) })
                    }
                }
                Text(
                    "${state.items.size} results",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
        } else if (!download.running) {
            item {
                EmptyState(
                    icon = Icons.Filled.Restaurant,
                    title = "Get all Lahore restaurants for free",
                    message = "Tap Download. Data comes from OpenStreetMap: no API key, no cost, works offline after.",
                )
            }
        }

        items(state.items, key = { it.osmId }) { r ->
            OsmRestaurantCard(r, onClick = { onRestaurantClick(r.osmId) })
        }

        if (stats.total > 0) {
            item { OsmAttribution(Modifier.padding(horizontal = 16.dp)) }
        }
    }
}

@Composable
private fun OsmRestaurantCard(r: OsmRestaurant, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(r.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(r.kindLabel, r.cuisine, r.area).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                r.address?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (r.googleStatus == OsmRestaurant.GOOGLE_LINKED) {
                Icon(
                    Icons.Filled.Link,
                    contentDescription = "Linked to Google",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OsmDetailScreen(
    onBack: () -> Unit,
    onOpenGoogleDetails: (String) -> Unit,
    onOpenMyRestaurant: (Long) -> Unit,
    viewModel: OsmDetailViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val restaurant by viewModel.restaurant.collectAsStateWithLifecycle()
    val hasKey by viewModel.hasKey.collectAsStateWithLifecycle()
    val r = restaurant

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(r?.name ?: "", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        if (r == null) {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            OsmDetailContent(r, padding, hasKey, viewModel, onOpenGoogleDetails, onOpenMyRestaurant)
        }
    }
}

@Composable
private fun OsmDetailContent(
    r: OsmRestaurant,
    padding: PaddingValues,
    hasKey: Boolean,
    viewModel: OsmDetailViewModel,
    onOpenGoogleDetails: (String) -> Unit,
    onOpenMyRestaurant: (Long) -> Unit,
) {
        val uriHandler = LocalUriHandler.current
        Column(
            Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(r.name, style = MaterialTheme.typography.headlineSmall)
            Text(
                listOfNotNull(r.kindLabel, r.cuisine).joinToString(" · "),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            DetailLine(Icons.Filled.Place, r.address ?: "${r.area}, Lahore")
            r.phone?.let { phone ->
                DetailLine(Icons.Filled.Phone, phone) {
                    uriHandler.openUri("tel:${phone.filter { c -> c.isDigit() || c == '+' }}")
                }
            }
            r.website?.let { site ->
                DetailLine(Icons.Filled.Language, site) {
                    uriHandler.openUri(if (site.startsWith("http")) site else "https://$site")
                }
            }
            r.openingHours?.let { DetailLine(Icons.Filled.Schedule, it) }

            Button(onClick = { uriHandler.openUri(googleMapsUrl(r)) }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Map, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Open in Google Maps (free)")
            }
            Text(
                if (r.googlePlaceId != null) "Linked to Google. Google Maps will show its reviews and photos."
                else "Not linked to Google yet. Google Maps will open at this location.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (r.googlePlaceId != null && hasKey) {
                OutlinedButton(onClick = { onOpenGoogleDetails(r.googlePlaceId) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.RateReview, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Google reviews in app (uses API)")
                }
            }
            OutlinedButton(
                onClick = { viewModel.addToMyRestaurants(onOpenMyRestaurant) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.AddBusiness, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add to My Restaurants (manage reviews)")
            }

            HorizontalDivider()
            Text(
                "Area: ${r.area} · Data updated ${formatDate(r.updatedAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OsmAttribution()
        }
}

@Composable
private fun DetailLine(icon: ImageVector, text: String, onClick: (() -> Unit)? = null) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(10.dp))
            Text(
                text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (onClick != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
