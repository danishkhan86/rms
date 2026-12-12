package com.example.restaurantreviews.ui.edit

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.ImeAction
import com.example.restaurantreviews.data.city.LocationHelper
import com.example.restaurantreviews.data.kindLabel
import com.example.restaurantreviews.ui.components.OsmAttribution
import com.example.restaurantreviews.ui.components.PinRed
import java.util.Locale
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.restaurantreviews.ui.AppViewModelProvider
import com.example.restaurantreviews.ui.components.RatingInput
import com.example.restaurantreviews.ui.components.priceLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FormScaffold(
    title: String,
    onClose: () -> Unit,
    onSave: () -> Unit,
    content: @Composable () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = "Cancel") }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            content()
            Button(onClick = onSave, modifier = Modifier.fillMaxWidth()) { Text("Save") }
        }
    }
}

@Composable
private fun RequiredField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    showError: Boolean,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    val isError = showError && value.isBlank()
    val supporting: (@Composable () -> Unit)? = if (isError) {
        { Text("Required") }
    } else {
        null
    }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        isError = isError,
        supportingText = supporting,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            keyboardType = keyboardType,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
fun RestaurantEditScreen(
    onDone: () -> Unit,
    onPickOnMap: (Double?, Double?) -> Unit,
    /** Point chosen on the map screen ("lat,lng"), handed back through the navigation entry */
    mapResult: String? = null,
    onMapResultUsed: () -> Unit = {},
    viewModel: RestaurantEditViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    LaunchedEffect(mapResult) {
        val parts = mapResult?.split(',') ?: return@LaunchedEffect
        val lat = parts.getOrNull(0)?.toDoubleOrNull()
        val lng = parts.getOrNull(1)?.toDoubleOrNull()
        onMapResultUsed()
        if (lat != null && lng != null) viewModel.onMapPoint(lat, lng)
    }
    val form = viewModel.form
    FormScaffold(
        title = if (viewModel.isEditing) "Edit restaurant" else "New restaurant",
        onClose = onDone,
        onSave = { viewModel.save(onSaved = onDone) },
    ) {
        val openMap = { viewModel.currentPoint.let { onPickOnMap(it?.first, it?.second) } }
        if (!viewModel.isEditing) {
            PlaceFinder(viewModel, onAddThroughMap = openMap)
        } else {
            LocationSection(viewModel, onSetOnMap = openMap)
        }
        GoogleLinkSection(viewModel)
        HorizontalDivider()
        RequiredField("Name", form.name, { viewModel.update(form.copy(name = it)) }, viewModel.showErrors)
        RequiredField("Cuisine (e.g. Italian)", form.cuisine, { viewModel.update(form.copy(cuisine = it)) }, viewModel.showErrors)
        RequiredField("Address", form.address, { viewModel.update(form.copy(address = it)) }, viewModel.showErrors)
        OutlinedTextField(
            value = form.phone,
            onValueChange = { viewModel.update(form.copy(phone = it)) },
            label = { Text("Phone (optional)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth(),
        )
        Text("Price level", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (level in 1..4) {
                FilterChip(
                    selected = form.priceLevel == level,
                    onClick = { viewModel.update(form.copy(priceLevel = level)) },
                    label = { Text(priceLabel(level)) },
                )
            }
        }
    }
}

/** "Find the restaurant" box: search OpenStreetMap by name or near you, then tap to fill the form. */
@Composable
private fun PlaceFinder(viewModel: RestaurantEditViewModel, onAddThroughMap: () -> Unit) {
    val finder = viewModel.finder
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) viewModel.nearMe() else viewModel.locationDenied()
    }

    val picked = finder.picked
    if (picked != null) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Row(Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Place, null)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(picked.place.name, style = MaterialTheme.typography.titleSmall)
                    Text(
                        if (finder.alreadySaved) "Already in your list. Saving updates it (no duplicate)."
                        else "Location and details picked from OpenStreetMap. You can still edit below.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                IconButton(onClick = viewModel::clearPick) { Icon(Icons.Filled.Close, contentDescription = "Clear") }
            }
        }
        OsmAttribution()
        return
    }

    finder.pin?.let { pin ->
        PinCard(pin, onChange = onAddThroughMap, onClear = viewModel::clearPick)
    }

    Text("Find the restaurant", style = MaterialTheme.typography.titleMedium)
    Text(
        "Tip: in the Google Maps app open the restaurant, tap Share and choose Review Manager. " +
            "Its name and exact location come here automatically.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.primary,
    )
    Text(
        "Search by name" + (viewModel.cityName?.let { " in $it" } ?: "") +
            " or pick one near you. Its name, address, location and details fill in automatically.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    OutlinedTextField(
        value = finder.query,
        onValueChange = viewModel::updateQuery,
        label = { Text("Restaurant name") },
        singleLine = true,
        leadingIcon = { Icon(Icons.Filled.Search, null) },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus(); viewModel.search() }),
        modifier = Modifier.fillMaxWidth(),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = { focus.clearFocus(); viewModel.search() },
            enabled = !finder.loading,
            modifier = Modifier.weight(1f),
        ) {
            Icon(Icons.Filled.Search, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Search")
        }
        OutlinedButton(
            onClick = {
                focus.clearFocus()
                if (LocationHelper.hasPermission(context)) viewModel.nearMe()
                else permissionLauncher.launch(LocationHelper.PERMISSIONS)
            },
            enabled = !finder.loading,
            modifier = Modifier.weight(1f),
        ) {
            Icon(Icons.Filled.MyLocation, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Near me")
        }
    }
    OutlinedButton(onClick = onAddThroughMap, enabled = !finder.loading, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Filled.Map, null, Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(if (finder.pin == null) "Add through map" else "Change location on map")
    }
    if (finder.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
    finder.message?.let {
        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (finder.results.isNotEmpty()) {
        Card {
            Column {
                finder.results.forEachIndexed { index, result ->
                    if (index > 0) HorizontalDivider()
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.pick(result) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(result.place.name, style = MaterialTheme.typography.titleSmall)
                        val details = listOfNotNull(
                            result.place.cuisine ?: kindLabel(result.place.kind),
                            result.distanceMeters?.let { distanceLabel(it) },
                        ).joinToString(" · ")
                        if (details.isNotEmpty()) {
                            Text(details, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        if (result.address.isNotBlank()) {
                            Text(result.address, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
        OsmAttribution()
    }
    Text(
        "Not listed? Fill in the form below yourself.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Google Place ID on the form: linked (with Check / Remove) or Find on Google. Free IDs-only lookup. */
@Composable
private fun GoogleLinkSection(viewModel: RestaurantEditViewModel) {
    val google = viewModel.google
    val uriHandler = LocalUriHandler.current
    val placeId = google.placeId
    Card {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (placeId != null) Icons.Filled.CheckCircle else Icons.Filled.Link,
                    null,
                    tint = if (placeId != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    when {
                        google.checking -> "Finding it on Google…"
                        placeId != null -> "Linked to Google"
                        else -> "Not linked to Google"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
            }
            if (google.checking) LinearProgressIndicator(Modifier.fillMaxWidth())
            google.message?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (!viewModel.canLinkGoogle && placeId == null) {
                Text(
                    "Add your Places API key in Settings to link restaurants with Google (free).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (placeId != null) {
                    OutlinedButton(onClick = {
                        uriHandler.openUri(
                            "https://www.google.com/maps/search/?api=1&query=" +
                                Uri.encode(viewModel.form.name.ifBlank { "Restaurant" }) +
                                "&query_place_id=" + Uri.encode(placeId)
                        )
                    }) { Text("Check on Google Maps") }
                    TextButton(onClick = viewModel::removeGoogleLink) { Text("Remove") }
                } else if (viewModel.canLinkGoogle) {
                    OutlinedButton(onClick = viewModel::findOnGoogle, enabled = !google.checking) {
                        Text("Find on Google")
                    }
                }
            }
        }
    }
}

/** The point set on the map, with its address. */
@Composable
private fun PinCard(pin: MapPin, onChange: () -> Unit, onClear: (() -> Unit)?) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Row(Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Place, null, tint = PinRed)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text("Location set on the map", style = MaterialTheme.typography.titleSmall)
                Text(
                    pin.address ?: String.format(Locale.US, "%.5f, %.5f", pin.latitude, pin.longitude),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            TextButton(onClick = onChange) { Text("Change") }
            if (onClear != null) {
                IconButton(onClick = onClear) { Icon(Icons.Filled.Close, contentDescription = "Clear") }
            }
        }
    }
}

/** Editing an existing restaurant: set or move its location on the map. */
@Composable
private fun LocationSection(viewModel: RestaurantEditViewModel, onSetOnMap: () -> Unit) {
    val finder = viewModel.finder
    val pin = finder.pin
    if (pin != null) {
        PinCard(pin, onChange = onSetOnMap, onClear = null)
    } else {
        val hasPoint = viewModel.currentPoint != null
        Text(
            if (hasPoint) "Location is saved. You can move it on the map." else "No location saved yet.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(onClick = onSetOnMap, enabled = !finder.loading, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Map, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (hasPoint) "Change location on map" else "Set location on map")
        }
    }
    if (finder.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
    finder.message?.takeIf { pin != null || finder.loading }?.let {
        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun distanceLabel(meters: Double): String =
    if (meters < 1_000) "${meters.toInt()} m away" else String.format(Locale.US, "%.1f km away", meters / 1_000)

@Composable
fun ReviewEditScreen(
    onDone: () -> Unit,
    viewModel: ReviewEditViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val form = viewModel.form
    val title = (if (viewModel.isEditing) "Edit review" else "New review") +
        viewModel.restaurantName.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()

    FormScaffold(title = title, onClose = onDone, onSave = { viewModel.save(onSaved = onDone) }) {
        RequiredField("Reviewer name", form.reviewerName, { viewModel.update(form.copy(reviewerName = it)) }, viewModel.showErrors)

        RatingInput("Overall rating", form.rating, { viewModel.update(form.copy(rating = it)) })
        if (viewModel.showErrors && form.rating == 0) {
            Text("Choose an overall rating", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        HorizontalDivider()
        RatingInput("Food", form.foodRating, { viewModel.update(form.copy(foodRating = it)) }, optional = true)
        RatingInput("Service", form.serviceRating, { viewModel.update(form.copy(serviceRating = it)) }, optional = true)
        RatingInput("Ambience", form.ambienceRating, { viewModel.update(form.copy(ambienceRating = it)) }, optional = true)
        HorizontalDivider()

        OutlinedTextField(
            value = form.title,
            onValueChange = { viewModel.update(form.copy(title = it)) },
            label = { Text("Headline (optional)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = form.comment,
            onValueChange = { viewModel.update(form.copy(comment = it)) },
            label = { Text("Comment (optional)") },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 120.dp),
        )
    }
}
