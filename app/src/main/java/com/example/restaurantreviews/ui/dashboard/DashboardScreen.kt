package com.example.restaurantreviews.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.restaurantreviews.data.ReviewWithRestaurant
import com.example.restaurantreviews.ui.AppViewModelProvider
import com.example.restaurantreviews.ui.components.RatingDistribution
import com.example.restaurantreviews.ui.components.RatingStars
import com.example.restaurantreviews.ui.components.StatTile
import com.example.restaurantreviews.ui.components.formatDate
import com.example.restaurantreviews.ui.components.formatRating

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onRestaurantClick: (Long) -> Unit,
    bottomBar: @Composable () -> Unit,
    viewModel: DashboardViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { TopAppBar(title = { Text("Dashboard") }) },
        bottomBar = bottomBar,
    ) { padding ->
        if (state.isLoading) {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            DashboardContent(state, padding, onRestaurantClick)
        }
    }
}

@Composable
private fun DashboardContent(
    state: DashboardUiState,
    padding: PaddingValues,
    onRestaurantClick: (Long) -> Unit,
) {
    val stats = state.stats
    LazyColumn(
        modifier = Modifier.padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Avg rating", if (stats.count == 0) "–" else formatRating(stats.average), Modifier.weight(1f))
                StatTile("Reviews", "${stats.count}", Modifier.weight(1f))
                StatTile("Restaurants", "${state.restaurantCount}", Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Awaiting reply", "${stats.unreplied}", Modifier.weight(1f))
                StatTile("Reply rate", "${(stats.replyRate * 100).toInt()}%", Modifier.weight(1f))
                StatTile("Flagged", "${stats.flagged}", Modifier.weight(1f))
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Rating breakdown", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.padding(4.dp))
                    RatingDistribution(stats.distribution, stats.count)
                }
            }
        }
        if (state.topRestaurants.isNotEmpty()) {
            item { SectionTitle("Top rated") }
            items(state.topRestaurants, key = { "top" + it.restaurant.id }) { r ->
                ListItem(
                    headlineContent = { Text(r.restaurant.name) },
                    supportingContent = { Text("${r.reviewCount} reviews") },
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RatingStars(r.avgRating ?: 0.0)
                            Spacer(Modifier.width(4.dp))
                            Text(formatRating(r.avgRating ?: 0.0))
                        }
                    },
                    modifier = Modifier.clickable { onRestaurantClick(r.restaurant.id) },
                )
            }
        }
        item { SectionTitle("Waiting for your reply") }
        if (state.needsReply.isEmpty()) {
            item { Hint("All caught up. Every review has a reply.") }
        } else {
            items(state.needsReply, key = { "reply" + it.review.id }) {
                ReviewRow(it) { onRestaurantClick(it.review.restaurantId) }
            }
        }
        item { SectionTitle("Recent negative reviews (1–2★)") }
        if (state.negative.isEmpty()) {
            item { Hint("No negative reviews. Nice work!") }
        } else {
            items(state.negative, key = { "neg" + it.review.id }) {
                ReviewRow(it) { onRestaurantClick(it.review.restaurantId) }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun ReviewRow(item: ReviewWithRestaurant, onClick: () -> Unit) {
    val review = item.review
    Column(Modifier.clickable(onClick = onClick)) {
        ListItem(
            overlineContent = { Text("${item.restaurantName} · ${formatDate(review.createdAt)}") },
            headlineContent = {
                Text(
                    review.title.ifBlank { review.comment },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            supportingContent = { Text("by ${review.reviewerName}") },
            trailingContent = { RatingStars(review.rating.toDouble(), starSize = 14.dp) },
        )
        HorizontalDivider()
    }
}
