package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ActiveSheet
import com.example.ui.components.MainOverlay
import com.example.ui.components.MidnightMapCanvas
import com.example.ui.overlays.CrashCountdownOverlay
import com.example.ui.overlays.DriverModeOverlay
import com.example.ui.sheets.AiSheetContent
import com.example.ui.sheets.AlertsSheetContent
import com.example.ui.sheets.CrashHistorySheetContent
import com.example.ui.sheets.HistorySheetContent
import com.example.ui.sheets.InstallSheetContent
import com.example.ui.sheets.LayersSheetContent
import com.example.ui.sheets.PlanSheetContent
import com.example.ui.sheets.SosSheetContent
import com.example.ui.theme.SafeRouteTheme
import com.example.viewmodel.SafeRouteViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        setContent {
            SafeRouteApp()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SafeRouteApp(vm: SafeRouteViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()

    SafeRouteTheme(darkTheme = state.isDarkTheme) {
        val locationLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { perms ->
            val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            vm.onLocationPermissionResult(granted)
        }

        val notificationLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            vm.onNotificationPermissionResult(granted)
        }

        val requestLocation = {
            if (!state.locationPermissionGranted) {
                locationLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            } else {
                vm.startLocationUpdates()
                vm.recenterOnMe()
            }
        }

        val requestNotifications = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                vm.onNotificationPermissionResult(true)
            }
        }

        BackHandler(enabled = state.crashCountdownActive) {
            vm.cancelCrashCountdown()
        }
        BackHandler(enabled = !state.crashCountdownActive && state.isDriverMode) {
            vm.exitDriverMode()
        }
        BackHandler(enabled = !state.crashCountdownActive && !state.isDriverMode && state.activeSheet != ActiveSheet.NONE) {
            vm.closeSheet()
        }
        BackHandler(enabled = !state.crashCountdownActive && !state.isDriverMode && state.activeSheet == ActiveSheet.NONE && state.isSearchExpanded) {
            vm.setSearchExpanded(false)
        }
        BackHandler(enabled = !state.crashCountdownActive && !state.isDriverMode && state.activeSheet == ActiveSheet.NONE && state.isTelemetryExpanded) {
            vm.toggleTelemetryExpanded()
        }

        Box(modifier = Modifier.fillMaxSize()) {
            MidnightMapCanvas(
                state = state,
                onDropPin = vm::dropPinAtCoordinate
            )

            if (!state.isDriverMode) {
                MainOverlay(
                    state = state,
                    onRequestLocation = requestLocation,
                    onSearchExpandedChange = vm::setSearchExpanded,
                    onSearchQueryChange = vm::updateSearchQuery,
                    onSearchSubmit = vm::searchAddressesNow,
                    onSelectDestination = vm::selectDestination,
                    onClearDestination = vm::clearDestination,
                    onSelectTravelMode = vm::selectTravelMode,
                    onSelectRoute = vm::selectRoute,
                    onOpenSheet = vm::openSheet,
                    onRecenter = vm::recenterOnMe,
                    onCycleThemeMode = vm::cycleThemeMode,
                    onTogglePinDropMode = vm::togglePinDropMode,
                    onToggleTelemetryExpanded = vm::toggleTelemetryExpanded,
                    onToggleTracking = vm::toggleTracking,
                    onStartNavigation = vm::startDriverMode,
                    onToggleHazardPicker = vm::toggleHazardPicker,
                    onReportHazard = vm::reportHazard
                )
            }

            if (state.activeSheet != ActiveSheet.NONE) {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = vm::closeSheet,
                    sheetState = sheetState,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    scrimColor = Color.Black.copy(alpha = 0.50f)
                ) {
                    when (state.activeSheet) {
                        ActiveSheet.SOS -> SosSheetContent(
                            state = state,
                            onSubmitCrash = { type, loc ->
                                vm.reportCrash(type, loc)
                                vm.openSheet(ActiveSheet.CRASH)
                            },
                            onTriggerTestCountdown = vm::triggerCrashCountdown
                        )
                        ActiveSheet.CRASH -> CrashHistorySheetContent(
                            state = state,
                            onHelpOnCrash = vm::helpOnCrash,
                            onMarkCleared = vm::markCrashCleared,
                            onOpenSos = { vm.openSheet(ActiveSheet.SOS) }
                        )
                        ActiveSheet.HISTORY -> HistorySheetContent(
                            trips = state.trips,
                            onDeleteTrip = vm::deleteTrip,
                            onClearAll = vm::clearAllTrips
                        )
                        ActiveSheet.ALERTS -> AlertsSheetContent(
                            state = state,
                            onRequestNotificationPermission = requestNotifications,
                            onSendTestNotification = vm::sendTestNotification,
                            onSpeakAllAlerts = vm::speakAllAlerts,
                            onToggleBanner = { enabled ->
                                vm.updateAlertSettings { it.copy(bannerEnabled = enabled) }
                            }
                        )
                        ActiveSheet.AI -> AiSheetContent(
                            state = state,
                            onRefreshAnalysis = { vm.refreshAiAnalysis(speak = false) },
                            onSpeakAnalysis = { vm.refreshAiAnalysis(speak = true) },
                            onUpdateSettings = vm::updateAlertSettings
                        )
                        ActiveSheet.PLAN -> PlanSheetContent(
                            plans = state.plans,
                            onAddPlan = vm::addTripPlan,
                            onCheckPlan = vm::checkTripPlan,
                            onDeletePlan = vm::deleteTripPlan
                        )
                        ActiveSheet.LAYERS -> LayersSheetContent(
                            state = state,
                            onToggleLayer = vm::toggleLayer,
                            onSelectVehicleProfile = vm::selectVehicleProfile
                        )
                        ActiveSheet.INSTALL -> InstallSheetContent()
                        ActiveSheet.NONE -> Unit
                    }
                }
            }

            if (state.isDriverMode) {
                DriverModeOverlay(
                    state = state,
                    onToggle3D = vm::toggleNav3D,
                    onAcceptAltRoute = vm::acceptAltRouteSuggestion,
                    onDismissAltRoute = vm::dismissAltRouteSuggestion,
                    onSpeakInstruction = {
                        val turn = state.selectedRoute?.nextTurn ?: "Düz hərəkət et"
                        vm.speakText(turn)
                    },
                    onSpeakWindWarning = {
                        vm.speakText("Külək sürəti ${state.weather.windMs} metr saniyə. Ehtiyatlı olun.")
                    },
                    onExit = vm::exitDriverMode,
                    onStopAndSave = vm::stopAndSaveTrip
                )
            }

            if (state.crashCountdownActive) {
                CrashCountdownOverlay(
                    secondsLeft = state.crashCountdownSec,
                    onCancel = vm::cancelCrashCountdown,
                    onSendSosNow = vm::sendEmergencyFromCountdown
                )
            }
        }
    }
}
