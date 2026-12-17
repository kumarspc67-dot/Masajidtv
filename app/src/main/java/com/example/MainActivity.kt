package com.example

import android.app.Activity
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.audio.PrayerAlertPlayer
import com.example.ui.screens.AdminHubScreen
import com.example.ui.screens.BackupRestoreScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.IqamahSettingsScreen
import com.example.ui.screens.IslamicHubScreen
import com.example.ui.screens.MosqueSettingsScreen
import com.example.ui.screens.PrayerScheduleSettingsScreen
import com.example.ui.screens.RunningTextAdminScreen
import com.example.data.remote.LocalWebTvServer
import com.example.ui.screens.ThemeSettingsScreen
import com.example.ui.screens.TvPreviewScreen
import com.example.ui.screens.WebTvAccessScreen
import com.example.ui.theme.LocalMasajidunPalette
import com.example.ui.theme.MasajidunTheme
import com.example.ui.viewmodel.MasajidunViewModel

object MasajidunRoutes {
    const val DASHBOARD = "dashboard"
    const val ISLAMIC_HUB = "islamic_hub"
    const val ADMIN_HUB = "admin_hub"
    const val MOSQUE_SETTINGS = "mosque_settings"
    const val PRAYER_SETTINGS = "prayer_settings"
    const val IQAMAH_SETTINGS = "iqamah_settings"
    const val RUNNING_TEXT_SETTINGS = "running_text_settings"
    const val THEME_SETTINGS = "theme_settings"
    const val TV_PREVIEW = "tv_preview"
    const val WEB_TV_ACCESS = "web_tv_access"
    const val BACKUP_RESTORE = "backup_restore"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as MasajidunApplication
        setContent {
            val viewModel: MasajidunViewModel = viewModel(
                factory = MasajidunViewModel.Factory(app.repository)
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(uiState) {
                app.webTvServer.updateState(uiState)
            }

            MasajidunTheme(settings = uiState.settings) {
                KeepScreenOnAndFullscreenEffect(
                    isFullscreen = uiState.isFullscreen,
                    isDarkTheme = LocalMasajidunPalette.current.isDark ||
                        uiState.effectiveMode == com.example.data.model.DisplayMode.SHOLAT
                )
                MasajidunNavHost(viewModel = viewModel, webTvServer = app.webTvServer)
            }
        }
    }
}

@Composable
private fun KeepScreenOnAndFullscreenEffect(
    isFullscreen: Boolean,
    isDarkTheme: Boolean
) {
    val view = LocalView.current
    val activity = view.context as? Activity

    DisposableEffect(activity) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(isFullscreen, isDarkTheme, activity) {
        val window = activity?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !isDarkTheme
        controller.isAppearanceLightNavigationBars = !isDarkTheme
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (isFullscreen) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}

@Composable
private fun MasajidunNavHost(
    viewModel: MasajidunViewModel,
    webTvServer: LocalWebTvServer
) {
    val navController = rememberNavController()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val alertPlayer = remember { PrayerAlertPlayer() }

    DisposableEffect(alertPlayer) {
        onDispose { alertPlayer.release() }
    }
    LaunchedEffect(viewModel, alertPlayer) {
        viewModel.alertEvents.collect { event ->
            alertPlayer.play(event)
        }
    }
    LaunchedEffect(state.isAlertMuted, alertPlayer) {
        if (state.isAlertMuted) {
            alertPlayer.stopCurrent()
        }
    }

    NavHost(
        navController = navController,
        startDestination = MasajidunRoutes.DASHBOARD
    ) {
        composable(MasajidunRoutes.DASHBOARD) {
            DashboardScreen(
                state = state,
                onRetrySync = { viewModel.syncPrayerTimes(forceRefresh = true) },
                onSelectMode = { mode -> viewModel.selectDisplayMode(mode) },
                onLaunchFullscreenMode = { mode -> viewModel.launchFullscreenMode(mode) },
                onCycleMode = { delta -> viewModel.cycleDisplayMode(delta) },
                onSkipAzanToIqamah = { viewModel.skipAzanToIqamah() },
                onToggleMute = { viewModel.toggleMuteAlert() },
                onStartSimulation = { viewModel.startAzanIqamahSimulation() },
                onStopSimulation = { viewModel.stopSimulationAndReturnAuto() },
                onToggleFullscreen = { viewModel.toggleFullscreen() },
                onExitFullscreen = { viewModel.setFullscreen(false) },
                onOpenIslamicHub = { navController.navigate(MasajidunRoutes.ISLAMIC_HUB) },
                onOpenAdmin = { navController.navigate(MasajidunRoutes.ADMIN_HUB) },
                onOpenRunningTextAdmin = { navController.navigate(MasajidunRoutes.RUNNING_TEXT_SETTINGS) },
                onOpenPrayerSettings = { navController.navigate(MasajidunRoutes.PRAYER_SETTINGS) },
                onOpenTvPreview = { navController.navigate(MasajidunRoutes.TV_PREVIEW) }
            )
        }

        composable(MasajidunRoutes.ISLAMIC_HUB) {
            IslamicHubScreen(
                state = state,
                onBack = { navController.popBackStack() }
            )
        }

        composable(MasajidunRoutes.ADMIN_HUB) {
            AdminHubScreen(
                state = state,
                onBackToDashboard = {
                    navController.popBackStack(MasajidunRoutes.DASHBOARD, inclusive = false)
                },
                onOpenMosqueSettings = { navController.navigate(MasajidunRoutes.MOSQUE_SETTINGS) },
                onOpenPrayerSettings = { navController.navigate(MasajidunRoutes.PRAYER_SETTINGS) },
                onOpenIqamahSettings = { navController.navigate(MasajidunRoutes.IQAMAH_SETTINGS) },
                onOpenRunningTextSettings = { navController.navigate(MasajidunRoutes.RUNNING_TEXT_SETTINGS) },
                onOpenThemeSettings = { navController.navigate(MasajidunRoutes.THEME_SETTINGS) },
                onOpenTvPreview = { navController.navigate(MasajidunRoutes.TV_PREVIEW) },
                onOpenWebTvAccess = { navController.navigate(MasajidunRoutes.WEB_TV_ACCESS) },
                onOpenBackupRestore = { navController.navigate(MasajidunRoutes.BACKUP_RESTORE) },
                onResetDefaults = { viewModel.resetSettingsToDefault() }
            )
        }

        composable(MasajidunRoutes.MOSQUE_SETTINGS) {
            MosqueSettingsScreen(
                settings = state.settings,
                onBack = { navController.popBackStack() },
                onSaveSettings = { transform -> viewModel.updateSettings(transform) },
                onPickLogo = { uri -> viewModel.savePickedLogoUri(uri) },
                onPickBackground = { uri -> viewModel.savePickedBackgroundUri(uri) }
            )
        }

        composable(MasajidunRoutes.PRAYER_SETTINGS) {
            PrayerScheduleSettingsScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onSaveSettings = { transform -> viewModel.updateSettings(transform) },
                onForceSync = { viewModel.syncPrayerTimes(forceRefresh = true) },
                onSearchCities = { query -> viewModel.searchCities(query) },
                onClearCitySearch = { viewModel.clearCitySearch() },
                onSelectCity = { city -> viewModel.selectCity(city) },
                onSelectFreeformCity = { city, country, tz ->
                    viewModel.selectFreeformCity(city, country, tz)
                },
                onSaveCoordinateLocation = { lat, lng, label, tz, method, school, sub, dzu, ash, mag, isy ->
                    viewModel.saveCoordinateLocation(
                        latitude = lat,
                        longitude = lng,
                        locationLabel = label,
                        timezone = tz,
                        calculationMethod = method,
                        asrSchool = school,
                        ihtiyatSubuh = sub,
                        ihtiyatDzuhur = dzu,
                        ihtiyatAshar = ash,
                        ihtiyatMaghrib = mag,
                        ihtiyatIsya = isy
                    )
                }
            )
        }

        composable(MasajidunRoutes.IQAMAH_SETTINGS) {
            IqamahSettingsScreen(
                settings = state.settings,
                onBack = { navController.popBackStack() },
                onSaveSettings = { transform -> viewModel.updateSettings(transform) },
                onTestAlertTone = { tone -> viewModel.playTestAlertTone(tone) },
                onSimulateOnDashboard = {
                    viewModel.startAzanIqamahSimulation()
                    navController.popBackStack(MasajidunRoutes.DASHBOARD, inclusive = false)
                },
                onTestIqamahPreview = {
                    viewModel.selectDisplayMode(com.example.data.model.DisplayMode.IQAMAH)
                    navController.navigate(MasajidunRoutes.TV_PREVIEW)
                }
            )
        }

        composable(MasajidunRoutes.RUNNING_TEXT_SETTINGS) {
            RunningTextAdminScreen(
                settings = state.settings,
                runningTexts = state.runningTexts,
                announcements = state.announcements,
                onBack = { navController.popBackStack() },
                onOpenTvPreview = { navController.navigate(MasajidunRoutes.TV_PREVIEW) },
                onSaveSettings = { transform -> viewModel.updateSettings(transform) },
                onResetStyle = { viewModel.resetRunningTextStyle() },
                onAddRunningText = { viewModel.addRunningText(it) },
                onEditRunningText = { item, text -> viewModel.updateRunningTextContent(item, text) },
                onMoveRunningText = { index, up -> viewModel.moveRunningText(index, up) },
                onToggleRunningText = { viewModel.toggleRunningText(it) },
                onSetAllRunningTextsEnabled = { viewModel.setAllRunningTextsEnabled(it) },
                onDeleteRunningText = { viewModel.deleteRunningText(it) },
                onAddAnnouncement = { t, d, c, s, sch ->
                    viewModel.addAnnouncement(t, d, c, s, sch)
                },
                onUpdateAnnouncement = { viewModel.updateAnnouncement(it) },
                onToggleAnnouncement = { viewModel.toggleAnnouncement(it) },
                onDeleteAnnouncement = { viewModel.deleteAnnouncement(it) }
            )
        }

        composable(MasajidunRoutes.THEME_SETTINGS) {
            ThemeSettingsScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onOpenTvPreview = { navController.navigate(MasajidunRoutes.TV_PREVIEW) },
                onSaveSettings = { transform -> viewModel.updateSettings(transform) },
                onPickBackground = { uri -> viewModel.savePickedBackgroundUri(uri) },
                onResetThemeStyle = { viewModel.resetThemeAndOrnament() }
            )
        }

        composable(MasajidunRoutes.TV_PREVIEW) {
            TvPreviewScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onSelectMode = { mode -> viewModel.selectDisplayMode(mode) },
                onToggleSimulation = {
                    if (state.isSimulationRunning) {
                        viewModel.stopSimulationAndReturnAuto()
                    } else {
                        viewModel.startAzanIqamahSimulation()
                    }
                },
                onSaveSettings = { transform -> viewModel.updateSettings(transform) },
                onRetrySync = { viewModel.syncPrayerTimes(forceRefresh = true) },
                onLaunchFullscreenDashboard = {
                    viewModel.setFullscreen(true)
                    navController.popBackStack(MasajidunRoutes.DASHBOARD, inclusive = false)
                }
            )
        }

        composable(MasajidunRoutes.WEB_TV_ACCESS) {
            WebTvAccessScreen(
                server = webTvServer,
                onBack = { navController.popBackStack() }
            )
        }

        composable(MasajidunRoutes.BACKUP_RESTORE) {
            BackupRestoreScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onExportBackup = { uri -> viewModel.exportBackupToUri(uri) },
                onReadBackup = { uri -> viewModel.readBackupFromUri(uri) },
                onRestoreBackup = { payload, options -> viewModel.restoreBackup(payload, options) }
            )
        }
    }
}
