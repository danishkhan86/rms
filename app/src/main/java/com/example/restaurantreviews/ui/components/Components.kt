package com.example.restaurantreviews.ui.components

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.restaurantreviews.data.Restaurant
import com.example.restaurantreviews.ui.theme.StarColor
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy").withZone(ZoneId.systemDefault())

fun formatDate(millis: Long): String = dateFormatter.format(Instant.ofEpochMilli(millis))
fun formatRating(value: Double): String = String.format(Locale.getDefault(), "%.1f", value)
fun priceLabel(level: Int): String = "$".repeat(level.coerceIn(1, 4))

/** Read-only star display. */
@Composable
fun RatingStars(rating: Double, modifier: Modifier = Modifier, starSize: Dp = 16.dp) {
    Row(
        modifier.semantics(mergeDescendants = true) {
            contentDescription = "Rated ${formatRating(rating)} out of 5"
        }
    ) {
        for (i in 1..5) {
            val filled = rating >= i - 0.5
            Icon(
                imageVector = if (filled) Icons.Filled.Star else Icons.Filled.StarBorder,
                contentDescription = null,
                tint = if (filled) StarColor else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(starSize),
            )
        }
    }
}

/** Tappable 1..5 star picker. If [optional], tapping the current value clears it to 0. */
@Composable
fun RatingInput(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    optional: Boolean = false,
) {
    Column(modifier) {
        Text(
            text = if (optional) "$label (optional)" else label,
            style = MaterialTheme.typography.labelLarge,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            for (i in 1..5) {
                IconButton(onClick = { onValueChange(if (optional && value == i) 0 else i) }) {
                    Icon(
                        imageVector = if (i <= value) Icons.Filled.Star else Icons.Filled.StarBorder,
                        contentDescription = "$label: $i star${if (i > 1) "s" else ""}",
                        tint = if (i <= value) StarColor else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
        }
    }
}

/** Horizontal bars showing how many reviews gave each star value. */
@Composable
fun RatingDistribution(distribution: Map<Int, Int>, total: Int, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (star in 5 downTo 1) {
            val count = distribution[star] ?: 0
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("$star", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(14.dp))
                Icon(Icons.Filled.Star, null, tint = StarColor, modifier = Modifier.size(12.dp))
                LinearProgressIndicator(
                    progress = { if (total == 0) 0f else count.toFloat() / total },
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    color = StarColor,
                    strokeCap = StrokeCap.Round,
                    drawStopIndicator = {},
                )
                Text(
                    "$count",
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(28.dp),
                )
            }
        }
    }
}

@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, message: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.outline)
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

const val OSM_COPYRIGHT_URL = "https://www.openstreetmap.org/copyright"

/** Required attribution for OpenStreetMap data (ODbL). */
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

/** Free Google Maps link (Maps URLs need no API key). Uses the Place ID when we have one. */
fun googleMapsUrl(r: Restaurant): String {
    val placeId = r.googlePlaceId
    val lat = r.latitude
    val lng = r.longitude
    return when {
        placeId != null ->
            "https://www.google.com/maps/search/?api=1&query=${Uri.encode(r.name)}&query_place_id=${Uri.encode(placeId)}"
        lat != null && lng != null -> "https://www.google.com/maps/search/?api=1&query=$lat,$lng"
        else -> "https://www.google.com/maps/search/?api=1&query=${Uri.encode(r.name + ", " + r.address)}"
    }
}
