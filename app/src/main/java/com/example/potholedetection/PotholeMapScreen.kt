package com.example.potholedetection

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

@Composable
fun PotholeMapScreen(onBack: () -> Unit) {

    val context = LocalContext.current

    val database = remember {
        AppDatabase.getDatabase(context)
    }

    val reports by database.reportDao()
        .getAllReports()
        .collectAsState(initial = emptyList())

    val mapView = remember {
        val prefs = context.getSharedPreferences("osmdroid", Context.MODE_PRIVATE)
        Configuration.getInstance().load(context, prefs)
        Configuration.getInstance().userAgentValue = "RoadVisionPotholeApp/1.0 (Android)"


        val osmTileSource = XYTileSource(
            "OSM-RoadVision",
            0,
            19,
            256,
            ".png",
            arrayOf("https://tile.openstreetmap.org/")
        )

        MapView(context).apply {
            setTileSource(osmTileSource)
            setMultiTouchControls(true)
            controller.setZoom(5.0)
            controller.setCenter(GeoPoint(22.0, 79.0))
        }
    }

    DisposableEffect(mapView) {
        mapView.onResume()
        onDispose {
            mapView.onPause()
            mapView.onDetach()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {

            Text(
                "Pothole Map",
                style = MaterialTheme.typography.headlineSmall
            )

            Button(onClick = onBack) {
                Text("Back")
            }
        }

        Text(
            "Total mapped reports: ${reports.size}",
            modifier = Modifier.padding(horizontal = 12.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        AndroidView(
            factory = { mapView },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),

            update = { map ->

                map.overlays.clear()

                reports.forEach { report ->

                    val marker = Marker(map)

                    marker.position = GeoPoint(
                        report.latitude,
                        report.longitude
                    )

                    marker.title =
                        "Pothole Report #${report.id}"

                    marker.snippet =
                        "Confidence: ${(report.confidence * 100).toInt()}%"

                    map.overlays.add(marker)
                }

                if (reports.isNotEmpty()) {
                    val latest = reports.last()
                    map.controller.setZoom(15.0)
                    map.controller.setCenter(GeoPoint(latest.latitude, latest.longitude))
                }

                map.invalidate()
            }
        )

        Text(
            "© OpenStreetMap contributors",
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(8.dp)
        )
    }
}