package com.mawaqeet.prayer

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.mawaqeet.prayer.core.PrayerType
import com.mawaqeet.prayer.ui.MainViewModel
import com.mawaqeet.prayer.ui.screens.AlarmsScreen
import com.mawaqeet.prayer.ui.screens.CalendarScreen
import com.mawaqeet.prayer.ui.screens.HomeScreen
import com.mawaqeet.prayer.ui.screens.QiblaAdhkarScreen
import com.mawaqeet.prayer.ui.screens.SettingsScreen
import com.mawaqeet.prayer.ui.screens.WidgetScreen
import com.mawaqeet.prayer.ui.theme.MawaqeetTheme
import androidx.compose.material.icons.rounded.CalendarMonth

private enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("الرئيسية", Icons.Rounded.Home),
    CALENDAR("التقويم", Icons.Rounded.CalendarMonth),
    ALARMS("المنبهات", Icons.Rounded.Alarm),
    QIBLA("القبلة", Icons.Rounded.Explore),
    SETTINGS("الإعدادات", Icons.Rounded.Settings)
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val state by viewModel.uiState.collectAsState()
            var selectedTab by remember { mutableStateOf(MainTab.HOME) }
            var showWidgetsPage by remember { mutableStateOf(false) }
            var qiblaInitialSubTab by remember { mutableIntStateOf(0) }
            var preselectedAlarmPrayer by remember { mutableStateOf<PrayerType?>(null) }
            var openCityPicker by remember { mutableStateOf(false) }
            var pickedAudio by remember { mutableStateOf<Pair<String, String>?>(null) }
            val snackbarHostState = remember { SnackbarHostState() }

            androidx.activity.compose.BackHandler(enabled = showWidgetsPage) {
                showWidgetsPage = false
            }

            // Request notification permission on Android 13+ once
            val notifPermissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val granted = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }

            // GPS Location permission launcher
            val locationPermissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) { perms ->
                val fine = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true
                val coarse = perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
                if (fine || coarse) {
                    fetchBestLastLocation()?.let { loc ->
                        viewModel.applyGpsCoordinates(loc.latitude, loc.longitude)
                    } ?: viewModel.showStatus("تعذر قراءة الموقع الآن — جرب اختيار المدينة يدوياً")
                } else {
                    viewModel.showStatus("تم رفض صلاحية الموقع — يمكنك اختيار مدينتك من القائمة")
                }
            }

            // Custom audio picker for Adhan MP3 / tone
            val audioPickerLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    runCatching {
                        contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                    val displayName = resolveDisplayName(uri) ?: "ملف أذان مخصص"
                    pickedAudio = uri.toString() to displayName
                }
            }

            LaunchedEffect(state.statusMessage) {
                val msg = state.statusMessage
                if (msg != null) {
                    snackbarHostState.showSnackbar(msg)
                    viewModel.clearStatus()
                }
            }

            MawaqeetTheme(themeMode = state.settings.appThemeMode) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            NavigationBar {
                                MainTab.entries.forEach { tab ->
                                    NavigationBarItem(
                                        selected = !showWidgetsPage && selectedTab == tab,
                                        onClick = {
                                            showWidgetsPage = false
                                            selectedTab = tab
                                        },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label, fontSize = 10.sp, maxLines = 1) }
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(modifier = Modifier.padding(innerPadding)) {
                            if (showWidgetsPage) {
                                WidgetScreen(
                                    state = state,
                                    onUpdateWidget = viewModel::updateWidgetSettings,
                                    onRefreshNow = viewModel::refreshWidgetsNow,
                                    onShowMessage = viewModel::showStatus
                                )
                            } else when (selectedTab) {
                                MainTab.HOME -> HomeScreen(
                                    state = state,
                                    onPrayerClick = { prayer ->
                                        preselectedAlarmPrayer = prayer
                                        selectedTab = MainTab.ALARMS
                                    },
                                    onCityClick = {
                                        openCityPicker = true
                                        selectedTab = MainTab.SETTINGS
                                    },
                                    onOpenCalendar = {
                                        selectedTab = MainTab.CALENDAR
                                    },
                                    onOpenQibla = {
                                        qiblaInitialSubTab = 0
                                        selectedTab = MainTab.QIBLA
                                    },
                                    onOpenAdhkar = {
                                        qiblaInitialSubTab = 1
                                        selectedTab = MainTab.QIBLA
                                    },
                                    onOpenWidgets = {
                                        showWidgetsPage = true
                                    }
                                )

                                MainTab.CALENDAR -> CalendarScreen(
                                    state = state
                                )

                                MainTab.ALARMS -> AlarmsScreen(
                                    state = state,
                                    preselectedPrayer = preselectedAlarmPrayer,
                                    onClearPreselectedPrayer = { preselectedAlarmPrayer = null },
                                    pickedCustomAudio = pickedAudio,
                                    onConsumePickedAudio = { pickedAudio = null },
                                    onRequestPickAudio = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                                    onSaveAlarm = viewModel::saveAlarm,
                                    onToggleAlarm = viewModel::toggleAlarm,
                                    onDeleteAlarm = viewModel::deleteAlarm,
                                    onTogglePreviewTone = viewModel::toggleTonePreview,
                                    onStopPreviewTone = viewModel::stopTonePreview,
                                    onTestAlarm = viewModel::triggerTestAlarm,
                                    nextTriggerProvider = viewModel::nextTriggerFor
                                )

                                MainTab.QIBLA -> QiblaAdhkarScreen(
                                    state = state,
                                    initialSubTab = qiblaInitialSubTab,
                                    onIncrementDhikr = viewModel::incrementDhikr,
                                    onResetGroup = viewModel::resetAdhkarGroup,
                                    onIncrementTasbeeh = viewModel::incrementTasbeeh,
                                    onResetTasbeeh = viewModel::resetTasbeeh,
                                    onSelectTasbeehPhrase = viewModel::selectTasbeehPhrase
                                )

                                MainTab.SETTINGS -> SettingsScreen(
                                    state = state,
                                    openCityPickerInitially = openCityPicker,
                                    onCityPickerOpened = { openCityPicker = false },
                                    onSelectCity = viewModel::selectCity,
                                    onRequestGpsLocation = {
                                        val fineOk = ContextCompat.checkSelfPermission(
                                            this@MainActivity,
                                            Manifest.permission.ACCESS_FINE_LOCATION
                                        ) == PackageManager.PERMISSION_GRANTED
                                        val coarseOk = ContextCompat.checkSelfPermission(
                                            this@MainActivity,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (fineOk || coarseOk) {
                                            fetchBestLastLocation()?.let { loc ->
                                                viewModel.applyGpsCoordinates(loc.latitude, loc.longitude)
                                            } ?: viewModel.showStatus("فعّل خدمة الموقع (GPS) أو اختر مدينتك يدوياً")
                                        } else {
                                            locationPermissionLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                                )
                                            )
                                        }
                                    },
                                    onUpdateSettings = viewModel::updateSettings,
                                    onAdjustPrayerOffset = viewModel::adjustPrayerOffset,
                                    onOpenWidgets = { showWidgetsPage = true }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun fetchBestLastLocation(): Location? {
        val lm = getSystemService(LOCATION_SERVICE) as LocationManager
        val providers = lm.getProviders(true)
        var best: Location? = null
        for (provider in providers) {
            val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
            if (best == null || loc.accuracy < best.accuracy) {
                best = loc
            }
        }
        return best
    }

    private fun resolveDisplayName(uri: android.net.Uri): String? {
        return runCatching {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }
}
