package com.example.restaurantreviews.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.restaurantreviews.ui.components.OsmMap
import com.example.restaurantreviews.ui.components.RedPin
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.restaurantreviews.data.Restaurant
import com.example.restaurantreviews.data.Review
import com.example.restaurantreviews.data.ReviewStats
import com.example.restaurantreviews.ui.AppViewModelProvider
import com.example.restaurantreviews.data.kindLabel
import com.example.restaurantreviews.ui.components.EmptyState
import com.example.restaurantreviews.ui.components.OsmAttribution
import com.example.restaurantreviews.ui.components.openInGoogleMaps
import com.example.restaurantreviews.ui.components.RatingDistribution
import com.example.restaurantreviews.ui.components.RatingStars
import com.example.restaurantreviews.ui.components.formatDate
import com.example.restaurantreviews.ui.components.formatRating
import com.example.restaurantreviews.ui.components.priceLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestaurantDetailScreen(
    onBack: () -> Unit,
    onEditRestaurant: (Long) -> Unit,
    onAddReview: (Long) -> Unit,
    onEditReview: (restaurantId: Long, reviewId: Long) -> Unit,
    onOpenGoogleDetails: (placeId: String) -> Unit,
    viewModel: RestaurantDetailViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val hasKey by viewModel.hasKey.collectAsStateWithLifecycle()
    val restaurant = state.restaurant

    var replyTarget by remember { mutableStateOf<Review?>(null) }
    var reviewToDelete by remember { mutableStateOf<Review?>(null) }
    var confirmDeleteRestaurant by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(restaurant?.name ?: "", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (restaurant != null) {
                        IconButton(onClick = { onEditRestaurant(restaurant.id) }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit restaurant")
                        }
                        IconButton(onClick = { confirmDeleteRestaurant = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete restaurant")
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (restaurant != null) {
                ExtendedFloatingActionButton(
                    onClick = { onAddReview(restaurant.id) },
                    icon = { Icon(Icons.Filled.RateReview, contentDescription = null) },
                    text = { Text("Add review") },
                )
            }
        },
    ) { padding ->
        when {
            state.isLoading -> Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            restaurant == null -> EmptyState(
                icon = Icons.Filled.SearchOff,
                title = "Restaurant not found",
                message = "It may have been deleted.",
                modifier = Modifier.padding(padding),
            )
            else -> LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    RestaurantHeader(
                        restaurant, state.stats, hasKey, onOpenGoogleDetails,
                        staticMapUrl = viewModel.staticMapUrl(restaurant),
                        mapHeaders = viewModel.mapHeaders,
                    )
                }
                item {
                    ReviewControls(
                        filter = state.filter,
                        sort = state.sort,
                        onFilter = viewModel::setFilter,
                        onSort = viewModel::setSort,
                    )
                }
                if (state.reviews.isEmpty()) {
                    item {
                        EmptyState(
                            icon = Icons.Outlined.ChatBubbleOutline,
                            title = if (state.stats.count == 0) "No reviews yet" else "Nothing here",
                            message = if (state.stats.count == 0) "Tap \"Add review\" to record the first one."
                            else "No reviews match this filter.",
                        )
                    }
                }
                items(state.reviews, key = { it.id }) { review ->
                    ReviewCard(
                        review = review,
                        onReply = { replyTarget = review },
                        onEdit = { onEditReview(review.restaurantId, review.id) },
                        onToggleFlag = { viewModel.toggleFlag(review) },
                        onDelete = { reviewToDelete = review },
                    )
                }
            }
        }
    }

    replyTarget?.let { review ->
        ReplyDialog(
            review = review,
            onDismiss = { replyTarget = null },
            onSave = { text ->
                viewModel.saveReply(review, text)
                replyTarget = null
            },
        )
    }

    reviewToDelete?.let { review ->
        ConfirmDialog(
            title = "Delete review?",
            message = "The review by ${review.reviewerName} will be removed permanently.",
            onConfirm = {
                viewModel.deleteReview(review)
                reviewToDelete = null
            },
            onDismiss = { reviewToDelete = null },
        )
    }

    if (confirmDeleteRestaurant && restaurant != null) {
        ConfirmDialog(
            title = "Delete ${restaurant.name}?",
            message = "This also deletes all ${state.stats.count} of its reviews. This cannot be undone.",
            onConfirm = {
                confirmDeleteRestaurant = false
                viewModel.deleteRestaurant(onDeleted = onBack)
            },
            onDismiss = { confirmDeleteRestaurant = false },
        )
    }
}

/**
 * Map box: a Google Static Map image with a red marker (needs the API key), else a free
 * OpenStreetMap map with a red pin. The button at the bottom centre (or a tap anywhere) opens Google Maps.
 * The Google image is never stored on the phone (memory only), per Google Maps terms.
 */
@Composable
private fun LocationPreview(
    latitude: Double,
    longitude: Double,
    staticMapUrl: String?,
    headers: Map<String, String>,
    buttonLabel: String,
    onOpen: () -> Unit,
) {
    val context = LocalContext.current
    var googleFailed by remember(staticMapUrl) { mutableStateOf(false) }
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(2f)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        if (staticMapUrl != null && !googleFailed) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(staticMapUrl)
                    .apply { headers.forEach { (k, v) -> addHeader(k, v) } }
                    .diskCachePolicy(CachePolicy.DISABLED)
                    .crossfade(true)
                    .build(),
                contentDescription = "Google map of this restaurant",
                contentScale = ContentScale.Crop,
                onError = { googleFailed = true },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            OsmMap(latitude, longitude, zoom = 17.0, interactive = false, modifier = Modifier.fillMaxSize())
            RedPin(Modifier.align(Alignment.Center))
            Text(
                "© OpenStreetMap contributors",
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
        // Tap anywhere on the map to open it
        Box(
            Modifier
                .matchParentSize()
                .clickable(onClick = onOpen)
        )
        Button(
            onClick = onOpen,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp),
        ) {
            Icon(Icons.Filled.Map, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(buttonLabel)
        }
    }
}

@Composable
private fun RestaurantHeader(
    restaurant: Restaurant,
    stats: ReviewStats,
    hasKey: Boolean,
    onOpenGoogleDetails: (String) -> Unit,
    staticMapUrl: String?,
    mapHeaders: Map<String, String>,
) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                listOfNotNull(
                    kindLabel(restaurant.kind),
                    restaurant.cuisine.takeIf { it != kindLabel(restaurant.kind) },
                    restaurant.area,
                    if (restaurant.osmId == null) priceLabel(restaurant.priceLevel) else null,
                ).joinToString(" · "),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            IconLine(Icons.Filled.Place, restaurant.address)
            if (restaurant.phone.isNotBlank()) {
                IconLine(Icons.Filled.Phone, restaurant.phone) {
                    uriHandler.openUri("tel:${restaurant.phone.filter { c -> c.isDigit() || c == '+' }}")
                }
            }
            restaurant.website?.let { site ->
                IconLine(Icons.Filled.Language, site) {
                    uriHandler.openUri(if (site.startsWith("http")) site else "https://$site")
                }
            }
            restaurant.openingHours?.let { IconLine(Icons.Filled.Schedule, it) }

            val mapsLabel = if (restaurant.googlePlaceId != null) "Google Maps: reviews & photos" else "Open in Google Maps"
            val lat = restaurant.latitude
            val lng = restaurant.longitude
            if (lat != null && lng != null) {
                LocationPreview(lat, lng, staticMapUrl, mapHeaders, mapsLabel) { openInGoogleMaps(context, restaurant) }
            } else {
                Button(onClick = { openInGoogleMaps(context, restaurant) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Map, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(mapsLabel)
                }
            }
            val placeId = restaurant.googlePlaceId
            if (placeId != null && hasKey) {
                OutlinedButton(onClick = { onOpenGoogleDetails(placeId) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Google reviews inside the app (uses API)")
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(96.dp)) {
                    Text(
                        if (stats.count == 0) "–" else formatRating(stats.average),
                        style = MaterialTheme.typography.displaySmall,
                    )
                    RatingStars(stats.average, starSize = 14.dp)
                    Text("${stats.count} reviews", style = MaterialTheme.typography.labelSmall)
                }
                Spacer(Modifier.width(12.dp))
                RatingDistribution(stats.distribution, stats.count, Modifier.weight(1f))
            }

            if (stats.count > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SubScore("Food", stats.foodAverage)
                    SubScore("Service", stats.serviceAverage)
                    SubScore("Ambience", stats.ambienceAverage)
                }
                Text(
                    "Replied to ${(stats.replyRate * 100).toInt()}% · ${stats.unreplied} awaiting reply · ${stats.flagged} flagged",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (restaurant.osmId != null) OsmAttribution()
        }
    }
}

@Composable
private fun IconLine(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    onClick: (() -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
    ) {
        Icon(icon, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(6.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (onClick != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun SubScore(label: String, value: Double?) {
    AssistChip(
        onClick = {},
        label = { Text("$label ${value?.let { formatRating(it) } ?: "–"}") },
    )
}

@Composable
private fun ReviewControls(
    filter: ReviewFilter,
    sort: ReviewSort,
    onFilter: (ReviewFilter) -> Unit,
    onSort: (ReviewSort) -> Unit,
) {
    var sortMenuOpen by remember { mutableStateOf(false) }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Reviews", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Box {
                TextButton(onClick = { sortMenuOpen = true }) {
                    Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(sort.label)
                }
                DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                    ReviewSort.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.label) },
                            onClick = {
                                onSort(option)
                                sortMenuOpen = false
                            },
                        )
                    }
                }
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ReviewFilter.entries) { option ->
                FilterChip(
                    selected = option == filter,
                    onClick = { onFilter(option) },
                    label = { Text(option.label) },
                )
            }
        }
    }
}

@Composable
private fun ReviewCard(
    review: Review,
    onReply: () -> Unit,
    onEdit: () -> Unit,
    onToggleFlag: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = if (review.isFlagged) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
        } else {
            CardDefaults.cardColors()
        },
    ) {
        Column(Modifier.padding(start = 16.dp, top = 8.dp, end = 4.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(review.reviewerName, style = MaterialTheme.typography.titleSmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RatingStars(review.rating.toDouble(), starSize = 14.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(formatDate(review.createdAt), style = MaterialTheme.typography.labelSmall)
                        if (review.isFlagged) {
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Filled.Flag, "Flagged", Modifier.size(14.dp), tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Review actions")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            leadingIcon = { Icon(Icons.Filled.Edit, null) },
                            onClick = { menuOpen = false; onEdit() },
                        )
                        DropdownMenuItem(
                            text = { Text(if (review.isFlagged) "Remove flag" else "Flag for moderation") },
                            leadingIcon = { Icon(Icons.Outlined.Flag, null) },
                            onClick = { menuOpen = false; onToggleFlag() },
                        )
                        DropdownMenuItem(
                            text = { Text("Delete") },
                            leadingIcon = { Icon(Icons.Filled.Delete, null) },
                            onClick = { menuOpen = false; onDelete() },
                        )
                    }
                }
            }
            Column(Modifier.padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (review.title.isNotBlank()) {
                    Text(review.title, style = MaterialTheme.typography.titleSmall)
                }
                if (review.comment.isNotBlank()) {
                    Text(review.comment, style = MaterialTheme.typography.bodyMedium)
                }
                if (review.ownerReply != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                    ) {
                        Column(Modifier.padding(10.dp)) {
                            Text(
                                "Your reply" + (review.replyAt?.let { " · ${formatDate(it)}" } ?: ""),
                                style = MaterialTheme.typography.labelMedium,
                            )
                            Text(review.ownerReply, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            TextButton(onClick = onReply) {
                Icon(Icons.AutoMirrored.Filled.Reply, null, Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (review.ownerReply == null) "Reply" else "Edit reply")
            }
        }
    }
}

@Composable
private fun ReplyDialog(review: Review, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember(review.id) { mutableStateOf(review.ownerReply.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reply to ${review.reviewerName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (review.comment.isNotBlank()) {
                    Text(
                        "“${review.comment}”",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Your reply") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp),
                )
                if (review.ownerReply != null) {
                    Text(
                        "Clear the text and save to remove the reply.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(text) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun ConfirmDialog(title: String, message: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Delete", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
