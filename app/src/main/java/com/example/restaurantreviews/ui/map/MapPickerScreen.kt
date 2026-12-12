package com.example.restaurantreviews.ui.map

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.restaurantreviews.data.city.CityRepository
import com.example.restaurantreviews.data.city.LocationHelper
import com.example.restaurantreviews.ui.AppViewModelProvider
import com.example.restaurantreviews.ui.components.OsmMap
import com.example.restaurantreviews.ui.components.RedPin
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView

/** Key under which the picked point ("lat,lng") is handed back to the previous screen. */
const val MAP_PICK_RESULT = "map_pick_result"

/** A place the map should move to. [id] makes repeated moves to the same spot still count. */
data class MapMove(val latitude: Double, val longitude: Double, val zoom: Double, val id: Long = System.nanoTime())

class MapPickerViewModel(
    savedStateHandle: SavedStateHandle,
    private val cities: CityRepository,
) : ViewModel() {
    /** Where the map starts: the given point, else the selected city, else the whole world. */
    val start: MapMove = run {
        val lat = savedStateHandle.get<String>("lat")?.toDoubleOrNull()
        val lng = savedStateHandle.get<String>("lng")?.toDoubleOrNull()
        val city = cities.selectedCity.value
        when {
            lat != null && lng != null -> MapMove(lat, lng, 18.0)
            city != null -> MapMove(city.latitude, city.longitude, 13.0)
            else -> MapMove(20.0, 0.0, 2.0)
        }
    }
    private val startsOnPoint = savedStateHandle.get<String>("lat") != null

    var query by mutableStateOf("")
    var busy by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>("Move the map so the red pin sits exactly on the restaurant.")
        private set
    var move by mutableStateOf<MapMove?>(null)
        private set

    /** True when we should jump to the phone's location on opening (no point given). */
    fun shouldStartAtMyLocation() = !startsOnPoint

    fun search() {
        val q = query.trim()
        if (q.length < 2) return
        busy = true
        viewModelScope.launch {
            try {
                val hit = cities.searchMapPlace(q).firstOrNull()
                if (hit == null) {
                    message = "Nothing found for \"$q\". Try a road, area or landmark."
                } else {
                    move = MapMove(hit.latitude, hit.longitude, 17.0)
                    message = hit.label
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message = e.message ?: "Search failed. Check the internet."
            } finally {
                busy = false
            }
        }
    }

    fun goToMyLocation(context: android.content.Context, quiet: Boolean = false) {
        busy = true
        viewModelScope.launch {
            val location = LocationHelper.currentLocation(context, precise = true)
            busy = false
            if (location == null) {
                if (!quiet) message = "Location is not available. Turn on location (GPS) and try again."
            } else {
                move = MapMove(location.latitude, location.longitude, 18.0)
            }
        }
    }

    fun locationDenied() { message = "Location permission is needed for \"My location\". You can still move the map." }
}

/** Full-screen OpenStreetMap map with a fixed red pin in the middle; the user moves the map under it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapPickerScreen(
    onBack: () -> Unit,
    onPicked: (Double, Double) -> Unit,
    viewModel: MapPickerViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    var mapView by remember { mutableStateOf<MapView?>(null) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) viewModel.goToMyLocation(context) else viewModel.locationDenied()
    }
    LaunchedEffect(Unit) {
        if (viewModel.shouldStartAtMyLocation() && LocationHelper.hasPermission(context)) {
            viewModel.goToMyLocation(context, quiet = true)
        }
    }
    LaunchedEffect(viewModel.move, mapView) {
        val m = viewModel.move ?: return@LaunchedEffect
        val map = mapView ?: return@LaunchedEffect
        map.controller.setZoom(m.zoom)
        map.controller.animateTo(GeoPoint(m.latitude, m.longitude))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pick the location") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            OutlinedTextField(
                value = viewModel.query,
                onValueChange = { viewModel.query = it },
                placeholder = { Text("Search a road, area or landmark") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = {
                    IconButton(onClick = { focus.clearFocus(); viewModel.search() }) {
                        Icon(Icons.Filled.Search, contentDescription = "Search")
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focus.clearFocus(); viewModel.search() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            )
            if (viewModel.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            Box(Modifier.weight(1f).fillMaxWidth()) {
                val start = viewModel.start
                OsmMap(
                    latitude = start.latitude,
                    longitude = start.longitude,
                    zoom = start.zoom,
                    interactive = true,
                    modifier = Modifier.fillMaxSize(),
                    onReady = { mapView = it },
                )
                RedPin(Modifier.align(Alignment.Center))
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    modifier = Modifier.align(Alignment.BottomStart),
                ) {
                    Text(
                        "© OpenStreetMap contributors",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                SmallFloatingActionButton(
                    onClick = {
                        if (LocationHelper.hasPermission(context)) viewModel.goToMyLocation(context)
                        else permissionLauncher.launch(LocationHelper.PERMISSIONS)
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                ) {
                    Icon(Icons.Filled.MyLocation, contentDescription = "My location")
                }
            }
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                viewModel.message?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row {
                    Button(
                        onClick = {
                            val center = mapView?.mapCenter ?: return@Button
                            onPicked(center.latitude, center.longitude)
                        },
                        enabled = mapView != null,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.Check, null)
                        Text("  Use this location")
                    }
                }
            }
        }
    }
}
