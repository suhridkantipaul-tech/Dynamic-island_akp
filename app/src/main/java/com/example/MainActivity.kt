package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.IslandPreferences
import com.example.manager.IslandStateManager
import com.example.ui.screens.CalibrationScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AppleBlue
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.IslandCard
import com.example.ui.theme.IslandTextPrimary
import com.example.ui.theme.IslandTextSecondary
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                MainContent()
            }
        }
    }
}

enum class NavigationTab(val title: String, val testTag: String) {
    STUDIO("Studio", "tab_studio"),
    CALIBRATION("Calibration", "tab_calibration"),
    SETTINGS("Settings", "tab_settings")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainContent() {
    val preferences = IslandPreferences.getInstance(androidx.compose.ui.platform.LocalContext.current)
    val stateManager = IslandStateManager.getInstance(androidx.compose.ui.platform.LocalContext.current)

    val settings by preferences.settings.collectAsState()
    val islandState by stateManager.state.collectAsState()

    var selectedTab by remember { mutableStateOf(NavigationTab.STUDIO) }

    // Request notification permission for Android 13+
    val context = androidx.compose.ui.platform.LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = DarkBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Dynamic Island",
                        color = IslandTextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkBackground,
                    titleContentColor = IslandTextPrimary
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = IslandCard,
                contentColor = IslandTextPrimary,
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .testTag("main_navigation_bar")
            ) {
                NavigationBarItem(
                    selected = selectedTab == NavigationTab.STUDIO,
                    onClick = { selectedTab = NavigationTab.STUDIO },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Sensors,
                            contentDescription = "Studio",
                            modifier = Modifier.size(22.dp)
                        )
                    },
                    label = { Text("Studio", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.White,
                        selectedTextColor = AppleBlue,
                        indicatorColor = AppleBlue,
                        unselectedIconColor = IslandTextSecondary,
                        unselectedTextColor = IslandTextSecondary
                    ),
                    modifier = Modifier.testTag(NavigationTab.STUDIO.testTag)
                )

                NavigationBarItem(
                    selected = selectedTab == NavigationTab.CALIBRATION,
                    onClick = { selectedTab = NavigationTab.CALIBRATION },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Calibration",
                            modifier = Modifier.size(22.dp)
                        )
                    },
                    label = { Text("Calibration", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.White,
                        selectedTextColor = AppleBlue,
                        indicatorColor = AppleBlue,
                        unselectedIconColor = IslandTextSecondary,
                        unselectedTextColor = IslandTextSecondary
                    ),
                    modifier = Modifier.testTag(NavigationTab.CALIBRATION.testTag)
                )

                NavigationBarItem(
                    selected = selectedTab == NavigationTab.SETTINGS,
                    onClick = { selectedTab = NavigationTab.SETTINGS },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.DisplaySettings,
                            contentDescription = "Settings",
                            modifier = Modifier.size(22.dp)
                        )
                    },
                    label = { Text("Settings", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.White,
                        selectedTextColor = AppleBlue,
                        indicatorColor = AppleBlue,
                        unselectedIconColor = IslandTextSecondary,
                        unselectedTextColor = IslandTextSecondary
                    ),
                    modifier = Modifier.testTag(NavigationTab.SETTINGS.testTag)
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(DarkBackground)
        ) {
            when (selectedTab) {
                NavigationTab.STUDIO -> {
                    DashboardScreen(
                        state = islandState,
                        settings = settings,
                        onSettingsChanged = { preferences.updateSettings(it) }
                    )
                }
                NavigationTab.CALIBRATION -> {
                    CalibrationScreen(
                        settings = settings,
                        onSettingsChanged = { preferences.updateSettings(it) }
                    )
                }
                NavigationTab.SETTINGS -> {
                    SettingsScreen(
                        settings = settings,
                        onSettingsChanged = { preferences.updateSettings(it) }
                    )
                }
            }
        }
    }
}
