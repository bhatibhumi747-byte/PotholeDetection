
package com.example.potholedetection

import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ReportsBackground = Color(0xFF101827)
private val ReportsCard = Color(0xFF1C293B)
private val ReportsAccent = Color(0xFF38BDF8)
private val ReportsMuted = Color(0xFFB0BECF)

@Composable
fun ReportsScreen(onBack: () -> Unit) {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val database = remember {
        AppDatabase.getDatabase(context)
    }

    val reportDao = remember {
        database.reportDao()
    }

    val reports by reportDao
        .getAllReports()
        .collectAsState(initial = emptyList())

    var selectedReport by remember {
        mutableStateOf<ReportEntity?>(null)
    }

    var reportsToExport by remember {
        mutableStateOf<List<ReportEntity>>(emptyList())
    }

    // PDF EXPORT
    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->

        if (uri != null && reportsToExport.isNotEmpty()) {

            scope.launch {
                try {

                    withContext(Dispatchers.IO) {

                        val outputStream = requireNotNull(
                            context.contentResolver.openOutputStream(uri)
                        ) {
                            "Unable to open selected file."
                        }

                        outputStream.use { stream ->
                            PdfReportExporter.exportReports(
                                context = context,
                                reports = reportsToExport,
                                outputStream = stream
                            )
                        }
                    }

                    Toast.makeText(
                        context,
                        "PDF exported successfully!",
                        Toast.LENGTH_LONG
                    ).show()

                } catch (e: Exception) {

                    Toast.makeText(
                        context,
                        "PDF export failed: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }

                reportsToExport = emptyList()
            }

        } else {
            reportsToExport = emptyList()
        }
    }

    // REPORT DETAILS
    selectedReport?.let { report ->

        ReportDetailsScreen(
            report = report,
            onBack = {
                selectedReport = null
            }
        )

        return
    }

    val syncedCount = reports.count { it.isSynced }
    val pendingCount = reports.count { !it.isSynced }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ReportsBackground)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {

        // COMPACT HEADER
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {

            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {

                Text(
                    "ROADVISION AI",
                    color = ReportsAccent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Report History",
                    color = Color.White,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Monitor detected potholes",
                    color = ReportsMuted,
                    fontSize = 10.sp
                )
            }

            OutlinedButton(
                onClick = onBack,
                contentPadding = PaddingValues(
                    horizontal = 15.dp,
                    vertical = 7.dp
                )
            ) {
                Text("Back", fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // COMPACT STATISTICS
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {

            CompactStatCard(
                title = "TOTAL REPORTS",
                value = reports.size.toString(),
                color = Color.White,
                modifier = Modifier.weight(1f)
            )

            CompactStatCard(
                title = "SYNCED",
                value = syncedCount.toString(),
                color = ReportsAccent,
                modifier = Modifier.weight(1f)
            )

            CompactStatCard(
                title = "PENDING",
                value = pendingCount.toString(),
                color = Color(0xFFFFB454),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // EXPORT BUTTON
        Button(
            onClick = {
                reportsToExport = reports.toList()
                pdfLauncher.launch("ROADVISION_All_Reports.pdf")
            },
            enabled = reports.isNotEmpty(),
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ReportsAccent,
                contentColor = ReportsBackground
            ),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(5.dp)
        ) {

            Text(
                "EXPORT ALL REPORTS AS PDF",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // RECENT REPORTS HEADER
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(
                "Recent Reports",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "${reports.size} records",
                color = ReportsMuted,
                fontSize = 11.sp
            )
        }

        Spacer(modifier = Modifier.height(9.dp))

        // REPORT LIST TAKES ALL REMAINING SPACE
        if (reports.isEmpty()) {

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {

                Text(
                    "No pothole reports saved yet.",
                    color = ReportsMuted
                )
            }

        } else {

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {

                items(
                    items = reports,
                    key = { it.id }
                ) { report ->

                    val formattedDate = remember(report.timestamp) {

                        SimpleDateFormat(
                            "dd MMM yyyy, hh:mm a",
                            Locale.getDefault()
                        ).format(Date(report.timestamp))
                    }

                    val reportImage = remember(report.photoPath) {

                        report.photoPath?.let { path ->
                            BitmapFactory.decodeFile(path)?.asImageBitmap()
                        }
                    }

                    // REPORT CARD
                    Card(
                        onClick = {
                            selectedReport = report
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = ReportsCard
                        )
                    ) {

                        Column(
                            modifier = Modifier.padding(13.dp)
                        ) {

                            // REPORT HEADER AND BADGES
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {

                                Text(
                                    "REPORT #${report.id}",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {

                                    ReportBadge(
                                        label = report.status.uppercase(),
                                        color = if (
                                            report.status.equals(
                                                "Resolved",
                                                ignoreCase = true
                                            )
                                        ) Color(0xFF4ADE80)
                                        else Color(0xFFFBBF24)
                                    )

                                    ReportBadge(
                                        label = if (report.isSynced)
                                            "☁ SYNCED"
                                        else
                                            "PENDING SYNC",
                                        color = if (report.isSynced)
                                            ReportsAccent
                                        else
                                            Color(0xFFFF9F43)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // PHOTO
                            if (reportImage != null) {

                                Image(
                                    bitmap = reportImage,
                                    contentDescription = "Pothole evidence",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(145.dp)
                                        .clip(RoundedCornerShape(11.dp)),
                                    contentScale = ContentScale.Crop
                                )

                            } else {

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(75.dp)
                                        .background(
                                            Color(0xFF26364A),
                                            RoundedCornerShape(11.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {

                                    Text(
                                        "Photo not available",
                                        color = ReportsMuted,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // CONFIDENCE
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {

                                Text(
                                    "AI CONFIDENCE",
                                    color = ReportsMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    "${(report.confidence * 100).toInt()}%",
                                    color = ReportsAccent,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.height(7.dp))

                            // LOCATION
                            Text(
                                "Latitude: ${report.latitude}",
                                color = Color.White,
                                fontSize = 11.sp
                            )

                            Text(
                                "Longitude: ${report.longitude}",
                                color = Color.White,
                                fontSize = 11.sp
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            // DATE
                            Text(
                                formattedDate,
                                color = ReportsMuted,
                                fontSize = 10.sp
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                "TAP TO VIEW FULL DETAILS →",
                                color = ReportsAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // INDIVIDUAL PDF EXPORT
                            OutlinedButton(
                                onClick = {
                                    reportsToExport = listOf(report)

                                    pdfLauncher.launch(
                                        "ROADVISION_Report_${report.id}.pdf"
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(38.dp),
                                contentPadding = PaddingValues(4.dp)
                            ) {

                                Text(
                                    "EXPORT THIS REPORT AS PDF",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// COMPACT STATISTICS CARD
@Composable
private fun CompactStatCard(
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = ReportsCard
        )
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 10.dp)
        ) {

            Text(
                title,
                color = ReportsMuted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                value,
                color = color,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// REUSABLE STATUS BADGE
@Composable
private fun ReportBadge(
    label: String,
    color: Color
) {

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .padding(
                horizontal = 9.dp,
                vertical = 5.dp
            )
    ) {

        Text(
            text = label,
            color = color,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
