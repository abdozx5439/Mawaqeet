package com.mawaqeet.prayer

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import java.util.concurrent.atomic.AtomicBoolean
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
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
import androidx.compose.runtime.mutableStateListOf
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

private sealed interface NavDestination {
    data class Tab(val tab: MainTab, val qiblaSubTab: Int = 0) : NavDestination
    data object Widgets : NavDestination
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val state by viewModel.uiState.collectAsState()
            val backStack = remember {
                mutableStateListOf<NavDestination>(NavDestination.Tab(MainTab.HOME))
            }
            val currentDestination = backStack.last()
            val showWidgetsPage = currentDestination is NavDestination.Widgets
            val selectedTab = (currentDestination as? NavDestination.Tab)?.tab ?: MainTab.SETTINGS
            val qiblaSubTab = (currentDestination as? NavDestination.Tab)?.qiblaSubTab ?: 0
            var preselectedAlarmPrayer by remember { mutableStateOf<PrayerType?>(null) }
            var openCityPicker by remember { mutableStateOf(false) }
            var pickedAudio by remember { mutableStateOf<Pair<String, String>?>(null) }
            val snackbarHostState = remember { SnackbarHostState() }

            fun navigateTo(destination: NavDestination) {
                if (destination is NavDestination.Tab && destination.tab == MainTab.HOME) {
                    viewModel.stopTonePreview()
                    backStack.clear()
                    backStack.add(NavDestination.Tab(MainTab.HOME))
                    return
                }
                if (backStack.lastOrNull() == destination) return
                if (currentDestination is NavDestination.Tab &&
                    currentDestination.tab == MainTab.ALARMS &&
                    (destination !is NavDestination.Tab || destination.tab != MainTab.ALARMS)
                ) {
                    viewModel.stopTonePreview()
                }
                if (backStack.size >= 25) {
                    backStack.removeAt(1)
                }
                backStack.add(destination)
            }

            fun navigateBack() {
                if (backStack.size > 1) {
                    if (currentDestination is NavDestination.Tab && currentDestination.tab == MainTab.ALARMS) {
                        viewModel.stopTonePreview()
                    }
                    backStack.removeAt(backStack.lastIndex)
                }
            }

            BackHandler(enabled = backStack.size > 1) {
                navigateBack()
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
                    requestAccurateLocation { loc ->
                        if (loc != null) {
                            viewModel.applyGpsCoordinates(loc.latitude, loc.longitude)
                        } else {
                            viewModel.setLocatingGps(false)
                            viewModel.showStatus("فعّل خدمة الموقع (GPS) أو اختر مدينتك/حيك يدوياً")
                        }
                    }
                } else {
                    viewModel.showStatus("تم رفض صلاحية الموقع — يمكنك اختيار مدينتك أو حيك من القائمة")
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
                                            navigateTo(NavDestination.Tab(tab))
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
                                        navigateTo(NavDestination.Tab(MainTab.ALARMS))
                                    },
                                    onCityClick = {
                                        openCityPicker = true
                                        navigateTo(NavDestination.Tab(MainTab.SETTINGS))
                                    },
                                    onOpenCalendar = {
                                        navigateTo(NavDestination.Tab(MainTab.CALENDAR))
                                    },
                                    onOpenQibla = {
                                        navigateTo(NavDestination.Tab(MainTab.QIBLA, qiblaSubTab = 0))
                                    },
                                    onOpenAdhkar = {
                                        navigateTo(NavDestination.Tab(MainTab.QIBLA, qiblaSubTab = 1))
                                    },
                                    onOpenWidgets = {
                                        navigateTo(NavDestination.Widgets)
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
                                    selectedSubTab = qiblaSubTab,
                                    onSelectSubTab = { subTab ->
                                        navigateTo(NavDestination.Tab(MainTab.QIBLA, qiblaSubTab = subTab))
                                    },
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
                                            requestAccurateLocation { loc ->
                                                if (loc != null) {
                                                    viewModel.applyGpsCoordinates(loc.latitude, loc.longitude)
                                                } else {
                                                    viewModel.setLocatingGps(false)
                                                    viewModel.showStatus("فعّل خدمة الموقع (GPS) أو اختر مدينتك/حيك يدوياً")
                                                }
                                            }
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
                                    onOpenWidgets = { navigateTo(NavDestination.Widgets) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun requestAccurateLocation(onResult: (Location?) -> Unit) {
        val lm = getSystemService(LOCATION_SERVICE) as LocationManager
        val enabledProviders = runCatching { lm.getProviders(true) }.getOrDefault(emptyList())
        if (enabledProviders.isEmpty()) {
            onResult(fetchBestLastLocation(lm))
            return
        }

        // Prefer high-accuracy GPS or Fused provider so we resolve district/neighborhood instead of governorate
        val orderedProviders = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && LocationManager.FUSED_PROVIDER in enabledProviders) {
                add(LocationManager.FUSED_PROVIDER)
            }
            if (LocationManager.GPS_PROVIDER in enabledProviders) add(LocationManager.GPS_PROVIDER)
            if (LocationManager.NETWORK_PROVIDER in enabledProviders) add(LocationManager.NETWORK_PROVIDER)
        }
        val chosenProvider = orderedProviders.firstOrNull() ?: enabledProviders.first()

        viewModel.setLocatingGps(true)
        val delivered = AtomicBoolean(false)
        val mainHandler = Handler(Looper.getMainLooper())
        val cancelSignal = CancellationSignal()

        fun finishWith(location: Location?) {
            if (delivered.compareAndSet(false, true)) {
                mainHandler.removeCallbacksAndMessages(null)
                runCatching { cancelSignal.cancel() }
                onResult(location ?: fetchBestLastLocation(lm))
            }
        }

        // Timeout after 7 seconds and fall back to the most accurate cached location
        mainHandler.postDelayed({ finishWith(null) }, 7_000L)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                lm.getCurrentLocation(
                    chosenProvider,
                    cancelSignal,
                    ContextCompat.getMainExecutor(this)
                ) { loc ->
                    // If chosen GPS provider returned null, try network before giving up
                    if (loc != null) {
                        finishWith(loc)
                    } else if (chosenProvider != LocationManager.NETWORK_PROVIDER &&
                        LocationManager.NETWORK_PROVIDER in enabledProviders
                    ) {
                        runCatching {
                            lm.getCurrentLocation(
                                LocationManager.NETWORK_PROVIDER,
                                cancelSignal,
                                ContextCompat.getMainExecutor(this)
                            ) { netLoc -> finishWith(netLoc) }
                        }.onFailure { finishWith(null) }
                    } else {
                        finishWith(null)
                    }
                }
            }.onFailure {
                finishWith(null)
            }
        } else {
            val singleListener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    runCatching { lm.removeUpdates(this) }
                    finishWith(location)
                }

                @Deprecated("Deprecated in Java")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
                override fun onProviderEnabled(provider: String) = Unit
                override fun onProviderDisabled(provider: String) = Unit
            }
            mainHandler.postDelayed({ runCatching { lm.removeUpdates(singleListener) } }, 7_000L)
            runCatching {
                @Suppress("DEPRECATION")
                lm.requestSingleUpdate(chosenProvider, singleListener, Looper.getMainLooper())
            }.onFailure {
                finishWith(null)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun fetchBestLastLocation(lm: LocationManager): Location? {
        val providers = runCatching { lm.getProviders(true) }.getOrDefault(emptyList())
        var best: Location? = null
        val now = System.currentTimeMillis()
        for (provider in providers) {
            val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
            if (best == null) {
                best = loc
                continue
            }
            // Prefer significantly fresher fixes, otherwise prefer better accuracy
            val locAgeMs = (now - loc.time).coerceAtLeast(0L)
            val bestAgeMs = (now - best.time).coerceAtLeast(0L)
            val locIsFresh = locAgeMs < 10 * 60_000L
            val bestIsFresh = bestAgeMs < 10 * 60_000L
            if ((locIsFresh && !bestIsFresh) || (locIsFresh == bestIsFresh && loc.accuracy < best.accuracy)) {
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
