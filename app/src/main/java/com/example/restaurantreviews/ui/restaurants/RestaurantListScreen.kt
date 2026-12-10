package com.example.restaurantreviews.ui.restaurants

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.restaurantreviews.data.RestaurantWithStats
import com.example.restaurantreviews.ui.AppViewModelProvider
import com.example.restaurantreviews.ui.components.EmptyState
import com.example.restaurantreviews.ui.components.RatingStars
import com.example.restaurantreviews.ui.components.formatRating
import com.example.restaurantreviews.ui.components.priceLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestaurantListScreen(
    onRestaurantClick: (Long) -> Unit,
    onAddRestaurant: () -> Unit,
    bottomBar: @Composable () -> Unit,
    viewModel: RestaurantListViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { TopAppBar(title = { Text("Restaurants") }) },
        bottomBar = bottomBar,
        floatingActionButton = {
            FloatingActionButton(onClick = onAddRestaurant) {
                Icon(Icons.Filled.Add, contentDescription = "Add restaurant")
            }
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                placeholder = { Text("Search name, cuisine or address") },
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(RestaurantSort.entries) { sort ->
                    FilterChip(
                        selected = state.sort == sort,
                        onClick = { viewModel.onSortChange(sort) },
                        label = { Text(sort.label) },
                    )
                }
            }

            when {
                state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                state.restaurants.isEmpty() -> EmptyState(
                    icon = Icons.Filled.Storefront,
                    title = if (state.isSearching) "No matches" else "No restaurants yet",
                    message = if (state.isSearching) "Try a different search." else "Tap + to add your first restaurant.",
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.restaurants, key = { it.restaurant.id }) { item ->
                        RestaurantCard(item, onClick = { onRestaurantClick(item.restaurant.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun RestaurantCard(item: RestaurantWithStats, onClick: () -> Unit) {
    val r = item.restaurant
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    r.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (item.unrepliedCount > 0) {
                    Badge(containerColor = MaterialTheme.colorScheme.primary) {
                        Text("${item.unrepliedCount} to reply")
                    }
                }
            }
            Text(
                "${r.cuisine} · ${priceLabel(r.priceLevel)} · ${r.address}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (item.reviewCount > 0 && item.avgRating != null) {
                    RatingStars(item.avgRating)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "${formatRating(item.avgRating)} (${item.reviewCount} review${if (item.reviewCount == 1) "" else "s"})",
                        style = MaterialTheme.typography.labelLarge,
                    )
                } else {
                    Text("No reviews yet", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.outline)
                }
            }
        }
    }
}
