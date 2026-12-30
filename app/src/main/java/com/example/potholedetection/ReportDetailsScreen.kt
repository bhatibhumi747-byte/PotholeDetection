
package com.example.potholedetection

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val DetailBackground = Color(0xFF101827)
private val DetailCard = Color(0xFF1C293B)
private val DetailAccent = Color(0xFF38BDF8)
private val DetailMuted = Color(0xFFB0BECF)

@Composable
fun ReportDetailsScreen(
    report: ReportEntity,
    onBack: () -> Unit
) {
    var showFullImage by remember { mutableStateOf(false) }

    val reportBitmap = remember(report.photoPath) {
        report.photoPath?.let { path ->
            if (File(path).exists()) {
                BitmapFactory.decodeFile(path)?.asImageBitmap()
            } else {
                null
            }
        }
    }

    val formattedDate = remember(report.timestamp) {
        SimpleDateFormat(
            "dd MMMM yyyy, hh:mm a",
            Locale.getDefault()
        ).format(Date(report.timestamp))
    }

    if (showFullImage && reportBitmap != null) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Black
        ) {
            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                Image(
                    bitmap = reportBitmap,
                    contentDescription = "Full pothole evidence",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )

                TextButton(
                    onClick = { showFullImage = false },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Text("← Back", color = Color.White)
                }
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DetailBackground)
            .verticalScroll(rememberScrollState())
            .padding(18.dp)
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "REPORT DETAILS",
                    color = DetailAccent,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Report #${report.id}",
                    color = Color.White,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(onClick = onBack) {
                Text("Back")
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = DetailCard
            ),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp)
            ) {

                Text(
                    "POTHOLE EVIDENCE",
                    color = DetailAccent,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelMedium
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (reportBitmap != null) {
                    Image(
                        bitmap = reportBitmap,
                        contentDescription = "Pothole evidence photo",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                            .clickable {
                                showFullImage = true
                            },
                        contentScale = ContentScale.Crop
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        "Tap image to view full screen",
                        color = DetailMuted,
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .background(
                                Color(0xFF26364A),
                                RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Photo not available",
                            color = DetailMuted
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        DetailInfoCard(
            title = "DETECTION INFORMATION"
        ) {
            DetailRow(
                "Confidence",
                "${(report.confidence * 100).toInt()}%"
            )

            DetailRow(
                "Report ID",
                "#${report.id}"
            )

            DetailRow(
                "Status",
                report.status
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        DetailInfoCard(
            title = "LOCATION INFORMATION"
        ) {
            DetailRow(
                "Latitude",
                report.latitude.toString()
            )

            DetailRow(
                "Longitude",
                report.longitude.toString()
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        DetailInfoCard(
            title = "DATE AND TIME"
        ) {
            DetailRow(
                "Detected on",
                formattedDate
            )
        }

        if (report.notes.isNotBlank()) {
            Spacer(modifier = Modifier.height(14.dp))

            DetailInfoCard(
                title = "REPORT NOTES"
            ) {
                Text(
                    report.notes,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun DetailInfoCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = DetailCard
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                title,
                color = DetailAccent,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelMedium
            )

            Spacer(modifier = Modifier.height(12.dp))

            content()
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
    ) {
        Text(
            label,
            color = DetailMuted,
            style = MaterialTheme.typography.bodySmall
        )

        Text(
            value,
            color = Color.White,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium
        )
    }
}
