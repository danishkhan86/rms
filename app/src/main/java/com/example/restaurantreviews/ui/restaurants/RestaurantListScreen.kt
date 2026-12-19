package com.example.restaurantreviews.ui.restaurants

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Surface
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.restaurantreviews.data.City
import com.example.restaurantreviews.data.Restaurant
import com.example.restaurantreviews.data.RestaurantWithStats
import com.example.restaurantreviews.data.city.LocationHelper
import com.example.restaurantreviews.data.kindLabel
import com.example.restaurantreviews.ui.AppViewModelProvider
import com.example.restaurantreviews.ui.components.EmptyState
import com.example.restaurantreviews.ui.components.OsmAttribution
import com.example.restaurantreviews.ui.components.RatingStars
import com.example.restaurantreviews.ui.components.formatDate
import com.example.restaurantreviews.ui.components.formatRating

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestaurantListScreen(
    onRestaurantClick: (Long) -> Unit,
    onAddRestaurant: () -> Unit,
    onChooseCity: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    bottomBar: @Composable () -> Unit,
    viewModel: RestaurantListViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val city by viewModel.city.collectAsStateWithLifecycle()
    val expanded by viewModel.expanded.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    // Letter picked on the A–Z bar; we scroll once that letter is the only open group
    var jumpTo by remember { mutableStateOf<Pair<String, Int>?>(null) }
    LaunchedEffect(jumpTo, expanded) {
        val target = jumpTo ?: return@LaunchedEffect
        if (expanded == setOf(target.first)) {
            // 3 items come before the first letter header (see the note in the list)
            listState.animateScrollToItem(3 + target.second)
            jumpTo = null
        }
    }
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val download by viewModel.download.collectAsStateWithLifecycle()
    val link by viewModel.link.collectAsStateWithLifecycle()
    val hasKey by viewModel.hasKey.collectAsStateWithLifecycle()
    val locate by viewModel.locate.collectAsStateWithLifecycle()
    var menuOpen by remember { mutableStateOf(false) }
    // Country lock (#14): tell the user when the phone is in a new country
    val countryNotice by viewModel.countryNotice.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(countryNotice) {
        val text = countryNotice ?: return@LaunchedEffect
        viewModel.countryNoticeShown()
        snackbar.showSnackbar(text, withDismissAction = true)
    }

    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.detectCity() else viewModel.onLocationDenied()
    }
    val useMyLocation = {
        if (LocationHelper.hasPermission(context)) viewModel.detectCity()
        else permissionLauncher.launch(LocationHelper.PERMISSION)
    }
    // First launch: pick the default city from the phone's location
    LaunchedEffect(Unit) {
        if (viewModel.shouldAutoDetect()) {
            viewModel.markAutoDetectTried()
            useMyLocation()
        }
    }

    // Back from an opened area returns to the short home screen
    BackHandler(enabled = state.area != null && query.isBlank()) { viewModel.selectArea(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column(Modifier.clickable(onClick = onChooseCity)) {
                        Text("Restaurants")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.LocationOn, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                            Text(
                                city?.label ?: "Choose city",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(Icons.Filled.ArrowDropDown, "Change city", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSearch) {
                        Icon(Icons.Filled.Search, contentDescription = "Search restaurants by location")
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "More")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("Change city") },
                                leadingIcon = { Icon(Icons.Filled.LocationOn, null) },
                                onClick = { menuOpen = false; onChooseCity() },
                            )
                            if (city != null) {
                                DropdownMenuItem(
                                    text = { Text("Update restaurants") },
                                    leadingIcon = { Icon(Icons.Filled.CloudDownload, null) },
                                    enabled = !download.running,
                                    onClick = { menuOpen = false; viewModel.downloadCity() },
                                )
                                DropdownMenuItem(
                                    text = { Text(if (link.running) "Pause Google linking" else "Link with Google") },
                                    leadingIcon = { Icon(Icons.Filled.Link, null) },
                                    onClick = {
                                        menuOpen = false
                                        when {
                                            link.running -> viewModel.stopLinking()
                                            hasKey -> viewModel.startLinking()
                                            else -> onOpenSettings()
                                        }
                                    },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Settings") },
                                leadingIcon = { Icon(Icons.Filled.Settings, null) },
                                onClick = { menuOpen = false; onOpenSettings() },
                            )
                        }
                    }
                },
            )
        },
        bottomBar = bottomBar,
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddRestaurant) {
                Icon(Icons.Filled.Add, contentDescription = "Add restaurant")
            }
        },
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Note: exactly 3 items come before the letter groups (city, controls, area header);
            // the A–Z bar relies on this to scroll to a letter.
            if (city == null) {
                item(key = "city") {
                    ChooseCityCard(
                        locating = locate.running,
                        error = locate.error,
                        onUseLocation = useMyLocation,
                        onChooseCity = onChooseCity,
                    )
                }
            } else {
                item(key = "city") {
                    CityStatusCard(
                        city = city!!,
                        total = stats.total,
                        linked = stats.linked ?: 0,
                        noMatch = stats.noMatch ?: 0,
                        downloadRunning = download.running,
                        downloadMessage = download.error ?: download.message,
                        downloadIsError = download.error != null,
                        linkRunning = link.running,
                        linkDone = link.done,
                        linkTotal = link.total,
                        linkMatched = link.matched,
                        linkMessage = link.message,
                        onDownload = viewModel::downloadCity,
                        onRetryNoMatch = viewModel::retryNoMatch,
                    )
                }
            }

            item(key = "controls") {
                OutlinedTextField(
                    value = query,
                    onValueChange = viewModel::onQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    placeholder = { Text("Search name, cuisine, area or address") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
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
                    if (city != null) {
                        items(KindFilter.entries) { k ->
                            FilterChip(selected = state.kind == k, onClick = { viewModel.selectKind(k) }, label = { Text(k.label) })
                        }
                    }
                    items(RestaurantSort.entries) { s ->
                        FilterChip(selected = state.sort == s, onClick = { viewModel.onSortChange(s) }, label = { Text(s.label) })
                    }
                }
            }

            when {
                state.isLoading -> item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                state.mode == ListMode.SEARCH -> {
                    item { SectionTitle("${state.restaurants.size} found") }
                    if (state.restaurants.isEmpty()) item {
                        EmptyState(icon = Icons.Filled.Storefront, title = "No matches", message = "Try a different name or filter.")
                    }
                    items(state.restaurants, key = { it.restaurant.id }) { item ->
                        RestaurantCard(item, onClick = { onRestaurantClick(item.restaurant.id) })
                    }
                }

                state.mode == ListMode.HOME -> {
                    if (state.areaEntries.isEmpty()) {
                        item {
                            EmptyState(
                                icon = Icons.Filled.Storefront,
                                title = if (state.isFiltering) "No matches" else "No restaurants yet",
                                message = if (state.isFiltering) "Try a different filter."
                                else "Choose your city to download its restaurants, or tap + to add one.",
                            )
                        }
                    } else {
                        item { SectionTitle("My restaurants (${state.mine.size})") }
                        if (state.mine.isEmpty()) item {
                            Text(
                                "Restaurants you review or add yourself show here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                        items(state.mine, key = { "mine_${it.restaurant.id}" }) { item ->
                            RestaurantCard(item, onClick = { onRestaurantClick(item.restaurant.id) })
                        }
                        item { SectionTitle("Areas") }
                        items(state.areaEntries, key = { "area_${it.key}" }) { entry ->
                            AreaRow(entry, onClick = { viewModel.selectArea(entry.key) })
                        }
                    }
                }

                else -> {
                    item(key = "areaHeader") {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 4.dp, end = 16.dp),
                            ) {
                                IconButton(onClick = { viewModel.selectArea(null) }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "All areas")
                                }
                                Text(
                                    state.areaLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text("${state.shownCount}", style = MaterialTheme.typography.labelLarge)
                            }
                            if (state.isGrouped && state.groups.size > 1) {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    itemsIndexed(state.groups, key = { _, g -> g.letter }) { index, group ->
                                        LetterChip(group.letter, selected = group.letter in expanded) {
                                            viewModel.showOnlyLetter(group.letter)
                                            jumpTo = group.letter to index
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (state.shownCount == 0) item {
                        EmptyState(icon = Icons.Filled.Storefront, title = "No matches", message = "Try a different filter.")
                    }
                    if (state.isGrouped) {
                        state.groups.forEach { group ->
                            val open = group.letter in expanded
                            item(key = "letter_${group.letter}") {
                                LetterHeader(group.letter, group.items.size, open) { viewModel.toggleLetter(group.letter) }
                            }
                            if (open) {
                                items(group.items, key = { it.restaurant.id }) { item ->
                                    RestaurantCard(item, onClick = { onRestaurantClick(item.restaurant.id) })
                                }
                            }
                        }
                    } else {
                        items(state.restaurants, key = { it.restaurant.id }) { item ->
                            RestaurantCard(item, onClick = { onRestaurantClick(item.restaurant.id) })
                        }
                    }
                }
            }

            if (city != null && stats.total > 0) {
                item { OsmAttribution(Modifier.padding(horizontal = 16.dp)) }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
    )
}

@Composable
private fun AreaRow(entry: AreaEntry, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (entry.key == AREA_ALL) Icons.Filled.Storefront else Icons.Filled.LocationOn,
                null,
                Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(12.dp))
            Text(
                entry.label,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text("${entry.count}", style = MaterialTheme.typography.labelLarge)
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
        }
    }
}

@Composable
private fun LetterChip(letter: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(36.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(letter, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun LetterHeader(letter: String, count: Int, open: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(letter, style = MaterialTheme.typography.titleLarge, modifier = Modifier.width(36.dp))
            Text(
                "$count restaurant${if (count == 1) "" else "s"}",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Icon(
                if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = if (open) "Close $letter" else "Open $letter",
            )
        }
    }
}

@Composable
private fun ChooseCityCard(
    locating: Boolean,
    error: String?,
    onUseLocation: () -> Unit,
    onChooseCity: () -> Unit,
) {
    Card(
        Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Where are you?", style = MaterialTheme.typography.titleMedium)
            Text(
                "We'll load every restaurant in your city for free from OpenStreetMap. Works in any country.",
                style = MaterialTheme.typography.bodyMedium,
            )
            if (locating) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Finding your city…")
                }
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onUseLocation, enabled = !locating) {
                    Icon(Icons.Filled.MyLocation, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Use my location")
                }
                OutlinedButton(onClick = onChooseCity) { Text("Choose city") }
            }
        }
    }
}

@Composable
private fun CityStatusCard(
    city: City,
    total: Int,
    linked: Int,
    noMatch: Int,
    downloadRunning: Boolean,
    downloadMessage: String?,
    downloadIsError: Boolean,
    linkRunning: Boolean,
    linkDone: Int,
    linkTotal: Int,
    linkMatched: Int,
    linkMessage: String?,
    onDownload: () -> Unit,
    onRetryNoMatch: () -> Unit,
) {
    val showCard = downloadRunning || downloadMessage != null || linkRunning || linkMessage != null ||
        city.downloadedAt == null || total == 0
    if (!showCard) {
        Text(
            "$total from OpenStreetMap · $linked linked to Google" +
                (city.downloadedAt?.let { " · updated ${formatDate(it)}" } ?: ""),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        return
    }
    Card(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                if (total == 0) "${city.name}: no restaurants downloaded yet"
                else "${city.name}: $total restaurants · $linked linked to Google",
                style = MaterialTheme.typography.titleSmall,
            )
            if (downloadRunning) LinearProgressIndicator(Modifier.fillMaxWidth())
            downloadMessage?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (downloadIsError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!downloadRunning && (total == 0 || downloadIsError)) {
                Button(onClick = onDownload) {
                    Icon(Icons.Filled.CloudDownload, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (total == 0) "Download restaurants" else "Try again")
                }
            }
            if (linkRunning || linkTotal > 0) {
                if (linkTotal > 0) {
                    LinearProgressIndicator(progress = { linkDone.toFloat() / linkTotal }, modifier = Modifier.fillMaxWidth())
                }
                Text("Google Place IDs: $linkDone/$linkTotal checked · $linkMatched found", style = MaterialTheme.typography.bodySmall)
            }
            linkMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            if (!linkRunning && noMatch > 0) {
                TextButton(onClick = onRetryNoMatch) { Text("Retry the $noMatch with no Google match") }
            }
        }
    }
}

@Composable
internal fun RestaurantCard(item: RestaurantWithStats, onClick: () -> Unit, distanceMeters: Double? = null) {
    val r = item.restaurant
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    r.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (r.googleStatus == Restaurant.GOOGLE_LINKED) {
                    Icon(Icons.Filled.Link, "Linked to Google", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(6.dp))
                }
                if (item.unrepliedCount > 0) {
                    Badge(containerColor = MaterialTheme.colorScheme.primary) { Text("${item.unrepliedCount} to reply") }
                }
            }
            Text(
                listOfNotNull(
                    distanceMeters?.let { distanceText(it) },
                    kindLabel(r.kind),
                    r.cuisine.takeIf { it != kindLabel(r.kind) },
                    r.area,
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (r.address.isNotBlank()) {
                Text(
                    r.address,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (item.reviewCount > 0 && item.avgRating != null) {
                    RatingStars(item.avgRating, starSize = 14.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "${formatRating(item.avgRating)} (${item.reviewCount} review${if (item.reviewCount == 1) "" else "s"})",
                        style = MaterialTheme.typography.labelMedium,
                    )
                } else {
                    Text("No reviews yet", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
                }
            }
        }
    }
}

/** "350 m away" / "1.2 km away" */
internal fun distanceText(meters: Double): String =
    if (meters < 1_000) "${meters.toInt()} m away"
    else String.format(java.util.Locale.US, "%.1f km away", meters / 1_000)
