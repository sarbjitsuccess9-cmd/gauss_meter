package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.CalibrationScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.InfoScreen
import com.example.ui.screens.MeterScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.GaussPowerTheme
import com.example.viewmodel.GaussMeterViewModel

const val ROUTE_METER = "meter"
const val ROUTE_CALIBRATION = "calibration"
const val ROUTE_HISTORY = "history"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_INFO = "info"

class MainActivity : ComponentActivity() {

    private val viewModel: GaussMeterViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            // Dynamically sync FLAG_KEEP_SCREEN_ON with user setting
            LaunchedEffect(settings.keepScreenOn) {
                if (settings.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            GaussPowerTheme(instrumentTheme = settings.theme) {
                GaussPowerAppRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun GaussPowerAppRoot(viewModel: GaussMeterViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val savedReadings by viewModel.savedReadings.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Strict lifecycle management: register sensors & audio on resume, unregister & stop on pause/screen-off
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onAppResumed()
                Lifecycle.Event.ON_PAUSE -> viewModel.onAppPaused()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.onAppPaused()
        }
    }

    // TalkBack accessibility announcements on magnetic field level changes (using updated UI wording)
    var lastAnnouncedLevel by remember { mutableStateOf(uiState.fieldLevel) }
    LaunchedEffect(uiState.fieldLevel) {
        if (uiState.fieldLevel != lastAnnouncedLevel) {
            lastAnnouncedLevel = uiState.fieldLevel
            @Suppress("DEPRECATION")
            view.announceForAccessibility(com.example.ui.theme.fieldLevelTalkBackAnnouncement(uiState.fieldLevel))
        }
    }

    // Short snackbar feedback for user actions
    LaunchedEffect(Unit) {
        viewModel.toastMessages.collect { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = ROUTE_METER
        ) {
            composable(ROUTE_METER) {
                MeterScreen(
                    uiState = uiState,
                    settings = settings,
                    onClearStats = viewModel::onClearStats,
                    onToggleHold = viewModel::onToggleHold,
                    onToggleMute = viewModel::onToggleMute,
                    onSetBaseline = viewModel::onSetBaseline,
                    onCycleUnit = viewModel::onCycleUnit,
                    onSelectSensitivity = viewModel::onSelectSensitivity,
                    onCycleSensitivity = viewModel::onCycleSensitivity,
                    onToggleMeterMode = viewModel::onToggleMeterMode,
                    onCycleDisplayTraceMode = viewModel::onCycleDisplayTraceMode,
                    onCycleTimeGraphSpeed = viewModel::onCycleTimeGraphSpeed,
                    onCycleSoundMode = viewModel::onCycleSoundMode,
                    onSelectSoundMode = viewModel::updateSoundMode,
                    onVolumeChange = viewModel::updateVolume,
                    onCopyReading = { text ->
                        viewModel.triggerClickHaptic()
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Gauss Power Reading", text))
                    },
                    onSaveReading = viewModel::saveCurrentReading,
                    onOpenCalibration = {
                        viewModel.triggerClickHaptic()
                        navController.navigate(ROUTE_CALIBRATION)
                    },
                    onOpenHistory = {
                        viewModel.triggerClickHaptic()
                        navController.navigate(ROUTE_HISTORY)
                    },
                    onOpenSettings = {
                        viewModel.triggerClickHaptic()
                        navController.navigate(ROUTE_SETTINGS)
                    },
                    onOpenInfo = {
                        viewModel.triggerClickHaptic()
                        navController.navigate(ROUTE_INFO)
                    }
                )
            }

            composable(ROUTE_CALIBRATION) {
                CalibrationScreen(
                    uiState = uiState,
                    calibration = settings.calibration,
                    onApplyOnePoint = viewModel::applyOnePointCalibration,
                    onApplyTwoPoint = viewModel::applyTwoPointCalibration,
                    onResetCalibration = viewModel::resetCalibration,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(ROUTE_HISTORY) {
                HistoryScreen(
                    readings = savedReadings,
                    searchQuery = searchQuery,
                    activeUnit = settings.unit,
                    onSearchQueryChange = viewModel::updateSearchQuery,
                    onDeleteReading = viewModel::deleteReading,
                    onDeleteAll = viewModel::deleteAllReadings,
                    onExportCsv = {
                        viewModel.exportCsv { uri ->
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/csv"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                putExtra(Intent.EXTRA_SUBJECT, "Gauss Power Magnetic Field Readings")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(
                                Intent.createChooser(shareIntent, context.getString(R.string.csv_export_chooser))
                            )
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(ROUTE_SETTINGS) {
                SettingsScreen(
                    settings = settings,
                    hasUncalibratedSensor = uiState.hardwareInfo.hasUncalibratedMagnetometer,
                    isFlashlightAvailable = uiState.isFlashlightAvailable,
                    onSelectUnit = viewModel::onSelectUnit,
                    onSelectSensitivity = viewModel::onSelectSensitivity,
                    onTimeConstantChange = viewModel::updateTimeConstant,
                    onUpdateIntervalChange = viewModel::updateIntervalMs,
                    onRawAbsoluteChange = viewModel::updateRawAbsoluteMode,
                    onUncalibratedSensorChange = viewModel::updateUseUncalibrated,
                    onSoundModeChange = viewModel::updateSoundMode,
                    onVolumeChange = viewModel::updateVolume,
                    onSoundThresholdChange = viewModel::updateSoundThresholdUt,
                    onAlarmThresholdChange = viewModel::updateAlarmThresholdUt,
                    onVibrationAlarmChange = viewModel::updateVibrationAlarm,
                    onFlashlightAlarmChange = viewModel::updateFlashlightAlarm,
                    onKeepScreenOnChange = viewModel::updateKeepScreenOn,
                    onThemeChange = viewModel::updateTheme,
                    onLanguageChange = viewModel::updateLanguage,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(ROUTE_INFO) {
                InfoScreen(
                    hardwareInfo = uiState.hardwareInfo,
                    isFlashlightAvailable = uiState.isFlashlightAvailable,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        )
    }
}
