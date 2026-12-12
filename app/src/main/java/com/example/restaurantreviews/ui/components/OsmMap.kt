package com.example.restaurantreviews.ui.components

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView

val PinRed = Color(0xFFE53935)

/**
 * Free OpenStreetMap map (osmdroid). [interactive] = false gives a still preview that ignores touches.
 * [onReady] hands out the MapView once, e.g. to read the centre the user moved to.
 */
@SuppressLint("ClickableViewAccessibility")
@Composable
fun OsmMap(
    latitude: Double,
    longitude: Double,
    zoom: Double,
    interactive: Boolean,
    modifier: Modifier = Modifier,
    onReady: (MapView) -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(interactive)
            isTilesScaledToDpi = true
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(zoom)
            controller.setCenter(GeoPoint(latitude, longitude))
            if (!interactive) setOnTouchListener { _, _ -> true }
        }
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }
    LaunchedEffect(Unit) { onReady(mapView) }
    LaunchedEffect(latitude, longitude) {
        if (!interactive) mapView.controller.setCenter(GeoPoint(latitude, longitude))
    }
    AndroidView(factory = { mapView }, modifier = modifier)
}

/** Red map pin whose tip sits exactly on the centre of the box it is aligned to. */
@Composable
fun RedPin(modifier: Modifier = Modifier) {
    Icon(
        Icons.Filled.Place,
        contentDescription = "Pin",
        tint = PinRed,
        modifier = modifier
            .offset(y = (-18).dp)
            .size(44.dp),
    )
}
