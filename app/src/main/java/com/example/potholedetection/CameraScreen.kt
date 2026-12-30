
package com.example.potholedetection

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Paint as AndroidPaint
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import android.util.Log
import android.widget.Toast

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import java.io.File
import java.util.concurrent.Executors
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

private val CameraBackground = Color(0xFF0B1423)
private val CameraSurface = Color(0xFF152438)
private val CameraCard = Color(0xFF1D3047)
private val CameraAccent = Color(0xFF20C4DC)
private val CameraMuted = Color(0xFF9AABBE)
private val CameraWhite = Color(0xFFF1F5F9)
private val CameraGreen = Color(0xFF4ADE80)

data class CameraDetection(
    val detection: Detection,
    val frameWidth: Int,
    val frameHeight: Int
)

@SuppressLint("MissingPermission")
@Composable
fun CameraScreen(onBack: () -> Unit) {

    var detectedBoxes by remember {
        mutableStateOf<List<CameraDetection>>(emptyList())
    }

    var latestBitmap by remember {
        mutableStateOf<Bitmap?>(null)
    }

    val latestBitmapState = rememberUpdatedState(latestBitmap)

    var reportStatus by remember {
        mutableStateOf("")
    }

    var isSaving by remember {
        mutableStateOf(false)
    }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    val database = remember {
        AppDatabase.getDatabase(context)
    }

    val reportDao = remember {
        database.reportDao()
    }



    var currentLocation by remember {
        mutableStateOf<Location?>(null)
    }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val locationManager = remember {
        context.getSystemService(
            android.content.Context.LOCATION_SERVICE
        ) as LocationManager
    }

    val onnxModel = remember {
        OnnxModel(context)
    }

    val analysisExecutor = remember {
        Executors.newSingleThreadExecutor()
    }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            hasPermission = granted
        }

    val locationPermissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->

            hasLocationPermission =
                permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                        permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        }

    LaunchedEffect(Unit) {

        if (!hasPermission) {
            permissionLauncher.launch(
                Manifest.permission.CAMERA
            )
        }

        if (!hasLocationPermission) {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            analysisExecutor.shutdown()

            latestBitmapState.value?.let {
                if (!it.isRecycled) {
                    it.recycle()
                }
            }
        }
    }

    // GPS location updates
    DisposableEffect(hasLocationPermission) {

        if (!hasLocationPermission) {
            onDispose { }
        } else {

            val listener = LocationListener { location ->

                currentLocation = location

                Log.d(
                    "PotholeGPS",
                    "Latitude: ${location.latitude}, Longitude: ${location.longitude}"
                )
            }

            try {

                val providers = locationManager.getProviders(true)

                for (provider in providers) {

                    try {

                        val lastLocation =
                            locationManager.getLastKnownLocation(provider)

                        if (lastLocation != null) {
                            currentLocation = lastLocation
                        }

                        locationManager.requestLocationUpdates(
                            provider,
                            2000L,
                            0f,
                            listener,
                            Looper.getMainLooper()
                        )

                    } catch (e: SecurityException) {
                        Log.e("PotholeGPS", "Provider permission error", e)
                    }
                }

            } catch (e: Exception) {
                Log.e("PotholeGPS", "GPS error", e)
            }

            onDispose {
                locationManager.removeUpdates(listener)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CameraBackground)
            .padding(horizontal = 16.dp)
    ) {

        // TOP HEADER
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CameraSurface)
            ) {
                Icon(
                    Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = CameraWhite
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    "LIVE DETECTION",
                    color = CameraWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "AI-powered road monitoring",
                    color = CameraMuted,
                    fontSize = 11.sp
                )
            }

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFF12352F))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(CameraGreen)
                )

                Spacer(modifier = Modifier.width(6.dp))

                Text(
                    "LIVE",
                    color = CameraGreen,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // CAMERA STATUS
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(CameraSurface)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Icon(
                Icons.Default.Shield,
                contentDescription = null,
                tint = CameraAccent,
                modifier = Modifier.size(21.dp)
            )

            Spacer(modifier = Modifier.width(9.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    "YOLO AI ENGINE",
                    color = CameraWhite,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Real-time pothole recognition",
                    color = CameraMuted,
                    fontSize = 10.sp
                )
            }

            Text(
                "ACTIVE",
                color = CameraGreen,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // CAMERA PREVIEW AREA
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.Black)
                .border(
                    1.dp,
                    CameraCard,
                    RoundedCornerShape(18.dp)
                )
        ) {

            if (hasPermission) {

                AndroidView(
                    factory = { ctx ->

                        val previewView = PreviewView(ctx).apply {
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                        }

                        val cameraProviderFuture =
                            ProcessCameraProvider.getInstance(ctx)

                        cameraProviderFuture.addListener({

                            try {

                                val cameraProvider =
                                    cameraProviderFuture.get()

                                val preview = Preview.Builder().build()

                                val imageAnalysis =
                                    ImageAnalysis.Builder()
                                        .setBackpressureStrategy(
                                            ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
                                        )
                                        .build()

                                var frameCounter = 0

                                imageAnalysis.setAnalyzer(
                                    analysisExecutor
                                ) { image ->

                                    try {

                                        frameCounter++

                                        if (frameCounter % 5 == 0) {

                                            val rotation =
                                                image.imageInfo.rotationDegrees

                                            val originalBitmap = image.toBitmap()

                                            val uprightBitmap =
                                                if (rotation != 0) {

                                                    val matrix = Matrix().apply {
                                                        postRotate(rotation.toFloat())
                                                    }

                                                    Bitmap.createBitmap(
                                                        originalBitmap,
                                                        0,
                                                        0,
                                                        originalBitmap.width,
                                                        originalBitmap.height,
                                                        matrix,
                                                        true
                                                    )

                                                } else {
                                                    originalBitmap
                                                }

                                            try {

                                                val detections =
                                                    onnxModel.detect(uprightBitmap)

                                                val frameWidth =
                                                    uprightBitmap.width

                                                val frameHeight =
                                                    uprightBitmap.height

                                                val cameraDetections =
                                                    detections.map {
                                                        CameraDetection(
                                                            detection = it,
                                                            frameWidth = frameWidth,
                                                            frameHeight = frameHeight
                                                        )
                                                    }

                                                val reportBitmap =
                                                    uprightBitmap.copy(
                                                        Bitmap.Config.ARGB_8888,
                                                        false
                                                    )

                                                android.os.Handler(
                                                    Looper.getMainLooper()
                                                ).post {

                                                    detectedBoxes =
                                                        cameraDetections

                                                    val oldBitmap = latestBitmap

                                                    latestBitmap = reportBitmap

                                                    if (
                                                        oldBitmap != null &&
                                                        !oldBitmap.isRecycled
                                                    ) {
                                                        oldBitmap.recycle()
                                                    }
                                                }

                                                Log.d(
                                                    "PotholeYOLO",
                                                    "Detections: ${detections.size}"
                                                )

                                            } finally {

                                                if (
                                                    uprightBitmap !== originalBitmap
                                                ) {
                                                    uprightBitmap.recycle()
                                                }

                                                originalBitmap.recycle()
                                            }
                                        }

                                    } catch (e: Exception) {

                                        Log.e(
                                            "PotholeYOLO",
                                            "Detection failed",
                                            e
                                        )

                                    } finally {
                                        image.close()
                                    }
                                }

                                preview.surfaceProvider =
                                    previewView.surfaceProvider

                                cameraProvider.unbindAll()

                                cameraProvider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    imageAnalysis
                                )

                            } catch (e: Exception) {

                                Log.e(
                                    "PotholeCamera",
                                    "Camera binding failed",
                                    e
                                )
                            }

                        }, ContextCompat.getMainExecutor(ctx))

                        previewView
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // YOLO BOUNDING BOX OVERLAY
                Canvas(
                    modifier = Modifier.fillMaxSize()
                ) {

                    val labelPaint = AndroidPaint().apply {
                        color = android.graphics.Color.WHITE
                        textSize = 32f
                        isFakeBoldText = true
                    }

                    detectedBoxes.forEach { item ->

                        val d = item.detection

                        val scale = maxOf(
                            size.width / item.frameWidth.toFloat(),
                            size.height / item.frameHeight.toFloat()
                        )

                        val displayedWidth =
                            item.frameWidth * scale

                        val displayedHeight =
                            item.frameHeight * scale

                        val offsetX =
                            (size.width - displayedWidth) / 2f

                        val offsetY =
                            (size.height - displayedHeight) / 2f

                        val left = d.x1 * scale + offsetX
                        val top = d.y1 * scale + offsetY
                        val right = d.x2 * scale + offsetX
                        val bottom = d.y2 * scale + offsetY

                        drawRect(
                            color = CameraAccent,
                            topLeft = androidx.compose.ui.geometry.Offset(
                                left,
                                top
                            ),
                            size = androidx.compose.ui.geometry.Size(
                                right - left,
                                bottom - top
                            ),
                            style = Stroke(width = 5f)
                        )

                        drawContext.canvas.nativeCanvas.drawText(
                            "POTHOLE ${(d.confidence * 100).toInt()}%",
                            left,
                            (top - 12f).coerceAtLeast(35f),
                            labelPaint
                        )
                    }
                }

                // CAMERA LABEL
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xCC0B1423))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Icon(
                        Icons.Default.Videocam,
                        contentDescription = null,
                        tint = CameraAccent,
                        modifier = Modifier.size(15.dp)
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Text(
                        "REAR CAMERA",
                        color = CameraWhite,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // DETECTION COUNTER
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xCC0B1423))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Text(
                        "DETECTED: ${detectedBoxes.size}",
                        color = CameraAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (detectedBoxes.isEmpty()) {

                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {

                        Icon(
                            Icons.Default.RadioButtonChecked,
                            contentDescription = null,
                            tint = CameraAccent,
                            modifier = Modifier.size(34.dp)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            "Scanning for potholes",
                            color = CameraWhite,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            "Keep the road visible in the camera",
                            color = CameraMuted,
                            fontSize = 10.sp
                        )
                    }
                }

            } else {

                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    Icon(
                        Icons.Default.Videocam,
                        contentDescription = null,
                        tint = CameraAccent,
                        modifier = Modifier.size(38.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        "Camera permission required",
                        color = CameraWhite
                    )

                    Button(
                        onClick = {
                            permissionLauncher.launch(
                                Manifest.permission.CAMERA
                            )
                        }
                    ) {
                        Text("Allow Camera")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // GPS INFORMATION CARD
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(CameraSurface)
                .padding(13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF123747)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.GpsFixed,
                    contentDescription = null,
                    tint = CameraAccent
                )
            }

            Spacer(modifier = Modifier.width(11.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    "GPS LOCATION",
                    color = CameraMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )

                if (currentLocation != null) {

                    Text(
                        "Lat: ${currentLocation!!.latitude}",
                        color = CameraWhite,
                        fontSize = 11.sp
                    )

                    Text(
                        "Long: ${currentLocation!!.longitude}",
                        color = CameraWhite,
                        fontSize = 11.sp
                    )

                } else {

                    Text(
                        "Getting GPS location...",
                        color = CameraWhite,
                        fontSize = 12.sp
                    )
                }
            }

            Icon(
                Icons.Default.LocationOn,
                contentDescription = null,
                tint = if (currentLocation != null) {
                    CameraGreen
                } else {
                    CameraMuted
                }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // DETECTION SUMMARY
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            CameraInfoCard(
                title = "DETECTIONS",
                value = detectedBoxes.size.toString(),
                modifier = Modifier.weight(1f)
            )

            CameraInfoCard(
                title = "GPS STATUS",
                value = if (currentLocation != null) "READY" else "WAITING",
                modifier = Modifier.weight(1f)
            )

            CameraInfoCard(
                title = "AI STATUS",
                value = "ACTIVE",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // SAVE REPORT BUTTON
        Button(
            onClick = {

                val detection =
                    detectedBoxes.maxByOrNull {
                        it.detection.confidence
                    }?.detection

                val location = currentLocation

                val bitmapToSave = latestBitmap?.let {
                    if (!it.isRecycled) {
                        it.copy(Bitmap.Config.ARGB_8888, false)
                    } else {
                        null
                    }
                }

                if (
                    detection != null &&
                    location != null &&
                    bitmapToSave != null
                ) {

                    isSaving = true
                    reportStatus = "Saving report and photo..."

                    val latitude = location.latitude
                    val longitude = location.longitude
                    val confidence = detection.confidence
                    val timestamp = System.currentTimeMillis()

                    coroutineScope.launch {

                        var savedPhotoPath: String? = null

                        try {

                            // Save the photo and report locally first.
                            val savedReport = withContext(Dispatchers.IO) {

                                savedPhotoPath =
                                    ReportImageStorage.saveImage(
                                        context,
                                        bitmapToSave
                                    )

                                val report = ReportEntity(
                                    confidence = confidence,
                                    latitude = latitude,
                                    longitude = longitude,
                                    timestamp = timestamp,
                                    photoPath = savedPhotoPath,
                                    notes = "",
                                    status = "Pending"
                                )

                                // Room returns the generated database ID.
                                val insertedId = reportDao.insertReport(report)

                                report.copy(id = insertedId.toInt())
                            }

                            reportStatus = "Saved locally. Uploading to cloud..."

                            // Upload the same report to the signed-in user's Firestore account.
                            FirestoreManager.uploadReport(savedReport) { success, message ->

                                if (success) {
                                    coroutineScope.launch {
                                        reportDao.markReportAsSynced(savedReport.id)
                                    }

                                    reportStatus = "Report saved locally and uploaded to cloud!"

                                    Toast.makeText(
                                        context,
                                        "Report saved and synced to cloud!",
                                        Toast.LENGTH_SHORT
                                    ).show()

                                    Log.d("PotholeReport", "Firestore upload successful")
                                } else {
                                    reportStatus = "Saved locally. Cloud upload failed."

                                    Toast.makeText(
                                        context,
                                        message ?: "Cloud upload failed. Report is saved on this device.",
                                        Toast.LENGTH_LONG
                                    ).show()

                                    Log.e(
                                        "PotholeReport",
                                        "Firestore upload failed: $message"
                                    )
                                }

                                isSaving = false
                            }

                        } catch (e: Exception) {

                            savedPhotoPath?.let {
                                File(it).delete()
                            }

                            reportStatus = "Unable to save report"
                            isSaving = false

                            Log.e(
                                "PotholeReport",
                                "Report save failed",
                                e
                            )

                            Toast.makeText(
                                context,
                                "Report saving failed",
                                Toast.LENGTH_SHORT
                            ).show()

                        } finally {

                            if (!bitmapToSave.isRecycled) {
                                bitmapToSave.recycle()
                            }
                        }
                    }

                } else {

                    reportStatus =
                        "Detection, GPS or camera image unavailable"
                }
            },
            enabled = detectedBoxes.isNotEmpty() &&
                    currentLocation != null &&
                    latestBitmap != null &&
                    !isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(13.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = CameraAccent,
                contentColor = Color(0xFF071421),
                disabledContainerColor = CameraCard,
                disabledContentColor = CameraMuted
            )
        ) {

            if (isSaving) {

                CircularProgressIndicator(
                    modifier = Modifier.size(19.dp),
                    color = Color(0xFF071421),
                    strokeWidth = 2.dp
                )

                Spacer(modifier = Modifier.width(9.dp))
            }

            Icon(
                Icons.Default.Report,
                contentDescription = null,
                modifier = Modifier.size(19.dp)
            )

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                if (isSaving) "SAVING REPORT..." else "REPORT POTHOLE",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }

        if (reportStatus.isNotEmpty()) {

            Text(
                text = reportStatus,
                color = if (
                    reportStatus.contains("successfully")
                ) CameraGreen else CameraMuted,
                fontSize = 11.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 7.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun CameraInfoCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CameraSurface)
            .padding(horizontal = 9.dp, vertical = 12.dp)
    ) {

        Text(
            title,
            color = CameraMuted,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(5.dp))

        Text(
            value,
            color = CameraAccent,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}