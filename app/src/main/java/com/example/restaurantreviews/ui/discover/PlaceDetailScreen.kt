package com.example.restaurantreviews.ui.discover

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.restaurantreviews.data.places.AuthorAttribution
import com.example.restaurantreviews.data.places.PlaceDetails
import com.example.restaurantreviews.data.places.PlaceReview
import com.example.restaurantreviews.ui.AppViewModelProvider
import com.example.restaurantreviews.ui.components.RatingStars
import com.example.restaurantreviews.ui.components.formatRating

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaceDetailScreen(
    onBack: () -> Unit,
    viewModel: PlaceDetailViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state = viewModel.state
    val isSaved by viewModel.isSaved.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.details?.name ?: "", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::toggleSave) {
                        Icon(
                            if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = if (isSaved) "Remove from saved" else "Save place",
                        )
                    }
                },
            )
        },
    ) { padding ->
        val details = state.details
        when {
            state.isLoading -> Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            details == null -> Column(
                Modifier
                    .padding(padding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(state.error ?: "Could not load this place.", style = MaterialTheme.typography.bodyLarge)
                Button(onClick = viewModel::load) { Text("Try again") }
            }
            else -> PlaceDetailContent(
                details = details,
                padding = padding,
                photoUrl = viewModel::photoUrl,
                headers = viewModel.authHeaders(),
            )
        }
    }
}

@Composable
private fun PlaceDetailContent(
    details: PlaceDetails,
    padding: PaddingValues,
    photoUrl: (String) -> String,
    headers: Map<String, String>,
) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.padding(padding),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (details.photos.isNotEmpty()) {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(details.photos, key = { it.name }) { photo ->
                        Column(Modifier.width(260.dp)) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(photoUrl(photo.name))
                                    .apply { headers.forEach { (k, v) -> addHeader(k, v) } }
                                    .crossfade(true)
                                    .build(),
                                contentDescription = "Photo of ${details.name}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(MaterialTheme.shapes.medium),
                            )
                            // Photo author attribution, as required by Google
                            photo.attributions.firstOrNull()?.let { author ->
                                AttributionLink("Photo: ${author.name}", author.uri)
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(details.name, style = MaterialTheme.typography.headlineSmall)
                val subtitle = listOfNotNull(details.typeLabel, details.priceLevel).joinToString(" · ")
                if (subtitle.isNotEmpty()) {
                    Text(subtitle, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                if (details.rating != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RatingStars(details.rating, starSize = 18.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "${formatRating(details.rating)} · ${details.ratingCount} Google reviews",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                InfoLine(Icons.Filled.Place, details.address)
                details.phone?.let { phone ->
                    InfoLine(Icons.Filled.Phone, phone) { uriHandler.openUri("tel:${phone.filter { c -> c.isDigit() || c == '+' }}") }
                }
                details.website?.let { site -> InfoLine(Icons.Filled.Language, site) { uriHandler.openUri(site) } }
                details.openNow?.let { open ->
                    InfoLine(Icons.Filled.Schedule, if (open) "Open now" else "Closed now")
                }
                details.googleMapsUri?.let { uri ->
                    OutlinedButton(onClick = { uriHandler.openUri(uri) }) {
                        Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open in Google Maps")
                    }
                }
            }
        }

        if (details.openingHours.isNotEmpty()) {
            item {
                Card(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Opening hours", style = MaterialTheme.typography.titleSmall)
                        details.openingHours.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
        }

        item {
            Text(
                "Reviews from Google",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        if (details.reviews.isEmpty()) {
            item {
                Text(
                    "No reviews available.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
        items(details.reviews) { review -> GoogleReviewItem(review) }

        item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                HorizontalDivider()
                GoogleMapsAttribution()
            }
        }
    }
}

@Composable
private fun GoogleReviewItem(review: PlaceReview) {
    val context = LocalContext.current
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (review.author.photoUri != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context).data(review.author.photoUri).crossfade(true).build(),
                    contentDescription = null,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape),
                )
                Spacer(Modifier.width(8.dp))
            }
            Column {
                // Author attribution (name linked to their Google profile), as required by Google
                AuthorName(review.author)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RatingStars(review.rating.toDouble(), starSize = 12.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(review.relativeTime, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        if (review.text.isNotBlank()) {
            Text(review.text, style = MaterialTheme.typography.bodyMedium)
        }
        HorizontalDivider(Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun AuthorName(author: AuthorAttribution) {
    val uriHandler = LocalUriHandler.current
    Text(
        author.name,
        style = MaterialTheme.typography.titleSmall,
        color = if (author.uri != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        modifier = if (author.uri != null) Modifier.clickable { uriHandler.openUri(author.uri) } else Modifier,
    )
}

@Composable
private fun AttributionLink(text: String, uri: String?) {
    val uriHandler = LocalUriHandler.current
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textDecoration = if (uri != null) TextDecoration.Underline else null,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = (if (uri != null) Modifier.clickable { uriHandler.openUri(uri) } else Modifier)
            .padding(top = 2.dp),
    )
}

@Composable
private fun InfoLine(icon: ImageVector, text: String, onClick: (() -> Unit)? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
    ) {
        Icon(icon, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(8.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (onClick != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}
