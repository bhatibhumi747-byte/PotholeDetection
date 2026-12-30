
package com.example.potholedetection

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val Background = Color(0xFF0B1423)
private val SurfaceDark = Color(0xFF152438)
private val CardDark = Color(0xFF1D3047)
private val AccentBlue = Color(0xFF20C4DC)
private val MutedText = Color(0xFF9AABBE)
private val WhiteText = Color(0xFFF1F5F9)
private val GreenStatus = Color(0xFF4ADE80)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                PotholeDashboard()
            }
        }
    }
}

@Composable
fun PotholeDashboard() {

    var isAuthenticated by remember {
        mutableStateOf(
            FirebaseAuthManager.getCurrentUserId() != null
        )
    }

    if (!isAuthenticated) {
        AuthScreen(
            onAuthenticated = {
                isAuthenticated = true
            }
        )
        return
    }

    var currentScreen by remember {
        mutableStateOf("Dashboard")
    }

    val drawerState = rememberDrawerState(
        initialValue = DrawerValue.Closed
    )

    val scope = rememberCoroutineScope()

    val context = androidx.compose.ui.platform.LocalContext.current

    val database = remember {
        AppDatabase.getDatabase(context)
    }

    val reportDao = database.reportDao()

    val reportCount by reportDao
        .getReportCount()
        .collectAsState(initial = 0)

    val allReports by reportDao
        .getAllReports()
        .collectAsState(initial = emptyList())

    // Existing screen navigation
    when (currentScreen) {

        "Live Detection" -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
            ) {
                CameraScreen(
                    onBack = {
                        currentScreen = "Dashboard"
                    }
                )
            }
            return
        }

        "Pothole Map" -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
            ) {
                PotholeMapScreen(
                    onBack = {
                        currentScreen = "Dashboard"
                    }
                )
            }
            return
        }

        "Reports & Data" -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
            ) {
                ReportsScreen(
                    onBack = {
                        currentScreen = "Dashboard"
                    }
                )
            }
            return
        }

        "System Analytics" -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
            ) {
                AnalyticsScreen(
                    reports = allReports,
                    onBack = {
                        currentScreen = "Dashboard"
                    }
                )
            }
            return
        }

        "Settings" -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
            ) {
                SettingsScreen(
                    onBack = {
                        currentScreen = "Dashboard"
                    }
                )
            }
            return
        }
    }

    ModalNavigationDrawer(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding(),
        drawerState = drawerState,

        drawerContent = {

            ModalDrawerSheet(
                modifier = Modifier.width(270.dp),

                drawerContainerColor = SurfaceDark,
                drawerContentColor = WhiteText,
                drawerShape = RoundedCornerShape(
                    topEnd = 18.dp,
                    bottomEnd = 18.dp
                )
            ){

                Spacer(modifier = Modifier.height(28.dp))

                Column(
                    modifier = Modifier.padding(horizontal = 22.dp)
                ) {

                    Text(
                        "ROADVISION",
                        color = WhiteText,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.ExtraBold
                    )

                    Text(
                        "AI ROAD MONITORING SYSTEM",
                        color = MutedText,
                        fontSize = 10.sp,
                        letterSpacing = 1.5.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Surface(
                        color = Color(0xFF12352D),
                        shape = CircleShape
                    ) {
                        Text(
                            "● ONLINE",
                            color = GreenStatus,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(
                                horizontal = 12.dp,
                                vertical = 7.dp
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                HorizontalDivider(
                    color = Color(0xFF334155)
                )

                Text(
                    "NAVIGATION",
                    color = MutedText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier.padding(
                        start = 22.dp,
                        top = 22.dp,
                        bottom = 12.dp
                    )
                )

                val menuItems = listOf(
                    "Dashboard",
                    "Live Detection",
                    "Pothole Map",
                    "Reports & Data",
                    "System Analytics",
                    "Settings",
                    "Logout"
                )

                menuItems.forEach { item ->

                    NavigationDrawerItem(
                        label = {
                            Text(
                                item,
                                fontSize = 14.sp,
                                fontWeight = if (
                                    currentScreen == item
                                ) FontWeight.Bold
                                else FontWeight.Medium
                            )
                        },

                        selected = currentScreen == item,

                        onClick = {
                            if (item == "Logout") {
                                FirebaseAuthManager.signOut()
                                isAuthenticated = false
                            } else {
                                currentScreen = item
                            }

                            scope.launch {
                                drawerState.close()
                            }
                        },

                        modifier = Modifier
                            .padding(
                                horizontal = 12.dp,
                                vertical = 3.dp
                            )
                            .height(48.dp),

                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = AccentBlue,
                            selectedTextColor = Background,
                            unselectedContainerColor = Color.Transparent,
                            unselectedTextColor = WhiteText
                        ),

                        shape = RoundedCornerShape(10.dp)
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                HorizontalDivider(
                    color = Color(0xFF334155)
                )

                Column(
                    modifier = Modifier.padding(20.dp)
                ) {

                    Text(
                        "ROADVISION AI",
                        color = WhiteText,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "Smart Civic Technology",
                        color = MutedText,
                        fontSize = 11.sp
                    )
                }
            }
        }
    ) {

        // NEW HOME SCREEN
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Background)
                .padding(horizontal = 18.dp)
        ) {

            Column(
                modifier = Modifier.fillMaxSize()
            ) {

                // TOP HEADER
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    TextButton(
                        onClick = {
                            scope.launch {
                                drawerState.open()
                            }
                        },
                        contentPadding = PaddingValues(5.dp)
                    ) {
                        Text(
                            "☰",
                            color = MutedText,
                            fontSize = 25.sp
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {

                        Text(
                            "ROADVISION",
                            color = WhiteText,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )

                        Text(
                            "AI ROAD MONITORING SYSTEM",
                            color = MutedText,
                            fontSize = 9.sp,
                            letterSpacing = 0.7.sp
                        )
                    }

                    Surface(
                        color = Color(0xFF12352D),
                        shape = CircleShape,
                        modifier = Modifier.border(
                            1.dp,
                            Color(0xFF246B57),
                            CircleShape
                        )
                    ) {

                        Row(
                            modifier = Modifier.padding(
                                horizontal = 11.dp,
                                vertical = 7.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {

                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(
                                        GreenStatus,
                                        CircleShape
                                    )
                            )

                            Spacer(modifier = Modifier.width(6.dp))

                            Text(
                                "ONLINE",
                                color = GreenStatus,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Text(
                        "♧",
                        color = MutedText,
                        fontSize = 23.sp
                    )
                }

                HorizontalDivider(
                    color = Color(0xFF26364A)
                )

                // CENTRE HERO SECTION
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {

                    // BADGE
                    Surface(
                        color = Color(0xFF123342),
                        shape = CircleShape,
                        modifier = Modifier.border(
                            1.dp,
                            Color(0xFF246174),
                            CircleShape
                        )
                    ) {

                        Text(
                            "AI-POWERED ROAD MONITORING",
                            color = AccentBlue,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            modifier = Modifier.padding(
                                horizontal = 14.dp,
                                vertical = 9.dp
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(28.dp))

                    // MAIN HEADING
                    Text(
                        "Smarter Roads.\nSafer Journeys.",
                        color = WhiteText,
                        fontSize = 37.sp,
                        lineHeight = 43.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    // DESCRIPTION
                    Text(
                        "Real-time automated pothole detection powered by computer vision. Scan roads, identify damage, and instantly log geo-tagged reports to help create safer journeys for everyone.",
                        color = MutedText,
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 5.dp)
                    )

                    Spacer(modifier = Modifier.height(34.dp))

                    // START DETECTION BUTTON
                    Button(
                        onClick = {
                            currentScreen = "Live Detection"
                        },
                        modifier = Modifier
                            .fillMaxWidth(0.88f)
                            .height(58.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentBlue,
                            contentColor = Background
                        )
                    ) {

                        Text(
                            "◉  START LIVE DETECTION  →",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // SYSTEM OVERVIEW
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    shape = RoundedCornerShape(17.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = CardDark
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        Color(0xFF35465B)
                    )
                ) {

                    Column(
                        modifier = Modifier.padding(15.dp)
                    ) {

                        Text(
                            "SYSTEM OVERVIEW",
                            color = MutedText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {

                            // REPORT COUNT
                            Column(
                                modifier = Modifier.weight(1f)
                            ) {

                                Text(
                                    "▣  $reportCount",
                                    color = WhiteText,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    "Total Reports",
                                    color = MutedText,
                                    fontSize = 10.sp
                                )
                            }

                            // STATUS
                            Column(
                                modifier = Modifier.weight(1f)
                            ) {

                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {

                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(
                                                GreenStatus,
                                                CircleShape
                                            )
                                    )

                                    Spacer(modifier = Modifier.width(6.dp))

                                    Text(
                                        "System Status",
                                        color = MutedText,
                                        fontSize = 10.sp
                                    )
                                }

                                Text(
                                    "Active",
                                    color = WhiteText,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(start = 14.dp)
                                )
                            }

                            // AI MODEL
                            Column(
                                modifier = Modifier.weight(0.85f)
                            ) {

                                Text(
                                    "◎  YOLOv8",
                                    color = WhiteText,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    "AI Model",
                                    color = MutedText,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }

                // BOTTOM HINT
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 9.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Text(
                        "Open Navigation Drawer (☰) for map & reports",
                        color = MutedText,
                        fontSize = 10.sp
                    )

                    Spacer(modifier = Modifier.width(9.dp))

                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(
                                MutedText,
                                CircleShape
                            )
                    )
                }
            }
        }
    }
}

// ANALYTICS SCREEN

@Composable
fun AnalyticsScreen(
    reports: List<ReportEntity>,
    onBack: () -> Unit
) {
    val totalReports = reports.size

    val pendingReports = reports.count {
        it.status.equals("Pending", ignoreCase = true)
    }

    val resolvedReports = reports.count {
        it.status.equals("Resolved", ignoreCase = true)
    }

    val averageConfidence = if (reports.isNotEmpty()) {
        reports.map { it.confidence }.average() * 100
    } else {
        0.0
    }

    SimpleModuleScreen(
        title = "SYSTEM ANALYTICS",
        subtitle = "ROADVISION monitoring overview",
        onBack = onBack
    ) {
        StatCard(
            title = "TOTAL REPORTS",
            value = totalReports.toString(),
            description = "All locally saved reports",
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatCard(
                title = "PENDING",
                value = pendingReports.toString(),
                description = "Awaiting action",
                modifier = Modifier.weight(1f),
                valueColor = Color(0xFFFFB454)
            )

            StatCard(
                title = "RESOLVED",
                value = resolvedReports.toString(),
                description = "Marked resolved",
                modifier = Modifier.weight(1f),
                valueColor = GreenStatus
            )
        }

        StatCard(
            title = "AVERAGE AI CONFIDENCE",
            value = String.format(
                java.util.Locale.US,
                "%.1f%%",
                averageConfidence
            ),
            description = "Average confidence of saved detections",
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            "RECENT REPORTS",
            color = AccentBlue,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )

        if (reports.isEmpty()) {
            Text(
                "No reports available yet.",
                color = MutedText
            )
        } else {
            reports.take(5).forEach { report ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = CardDark
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            "Report #${report.id}",
                            color = WhiteText,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "Confidence: ${
                                String.format(
                                    java.util.Locale.US,
                                    "%.1f%%",
                                    report.confidence * 100
                                )
                            }",
                            color = AccentBlue,
                            fontSize = 12.sp
                        )

                        Text(
                            "Status: ${report.status}",
                            color = MutedText,
                            fontSize = 12.sp
                        )

                        Text(
                            "Lat: ${report.latitude}, Long: ${report.longitude}",
                            color = MutedText,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        Text(
            "Analytics are calculated from your local Room database.",
            color = MutedText,
            fontSize = 11.sp
        )
    }
}


// SETTINGS SCREEN
@Composable
fun SettingsScreen(onBack: () -> Unit) {

    SimpleModuleScreen(
        title = "SETTINGS",
        subtitle = "ROADVISION application settings",
        onBack = onBack
    ) {

        Text(
            "Application: ROADVISION AI",
            color = WhiteText
        )

        Text(
            "Detection model: YOLOv8",
            color = MutedText
        )

        Text(
            "Storage: Local Room Database",
            color = MutedText
        )

        Text(
            "More settings will be added later.",
            color = MutedText
        )
    }
}

// COMMON MODULE SCREEN
@Composable
fun SimpleModuleScreen(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {

        OutlinedButton(onClick = onBack) {
            Text("← Back")
        }

        Text(
            title,
            color = AccentBlue,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            subtitle,
            color = WhiteText,
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content
        )
    }
}

// STATISTICS CARD
@Composable
fun StatCard(
    title: String,
    value: String,
    description: String,
    modifier: Modifier = Modifier,
    valueColor: Color = AccentBlue
) {

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = CardDark
        ),
        shape = RoundedCornerShape(16.dp)
    ) {

        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Text(
                title,
                color = MutedText,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                value,
                color = valueColor,
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Text(
                description,
                color = MutedText,
                fontSize = 10.sp
            )
        }
    }
}
