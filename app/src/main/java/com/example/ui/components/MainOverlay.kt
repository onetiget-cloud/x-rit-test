package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sos
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TurnRight
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ActiveSheet
import com.example.data.BakuPlace
import com.example.data.HAZARD_TYPES
import com.example.data.RouteOption
import com.example.data.ThemeMode
import com.example.data.TravelMode
import com.example.ui.theme.BlueInfo
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.GoldWarn
import com.example.ui.theme.MintSafe
import com.example.ui.theme.OnGoldWarn
import com.example.ui.theme.OnMintSafe
import com.example.viewmodel.SafeRouteUiState
import java.util.Locale

@Composable
fun MainOverlay(
    state: SafeRouteUiState,
    onRequestLocation: () -> Unit,
    onSearchExpandedChange: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onSelectDestination: (BakuPlace) -> Unit,
    onClearDestination: () -> Unit,
    onSelectTravelMode: (TravelMode) -> Unit,
    onSelectRoute: (String) -> Unit,
    onOpenSheet: (ActiveSheet) -> Unit,
    onRecenter: () -> Unit,
    onCycleThemeMode: () -> Unit,
    onTogglePinDropMode: () -> Unit,
    onToggleTelemetryExpanded: () -> Unit,
    onToggleTracking: () -> Unit,
    onStartNavigation: () -> Unit,
    onToggleHazardPicker: () -> Unit,
    onReportHazard: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val surfaceGlass = MaterialTheme.colorScheme.surface.copy(alpha = if (state.isDarkTheme) 0.90f else 0.95f)
    val surfaceVar = MaterialTheme.colorScheme.surfaceVariant
    val onSurf = MaterialTheme.colorScheme.onSurface
    val onMuted = MaterialTheme.colorScheme.onSurfaceVariant
    val borderCol = MaterialTheme.colorScheme.outlineVariant
    val accentPrimary = MaterialTheme.colorScheme.primary

    Box(modifier = modifier.fillMaxSize()) {
        // TOP: Minimal Search Bar + Live Warnings
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(top = topInset + 10.dp, start = 12.dp, end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Clean Search Bar Pill
            Surface(
                color = surfaceGlass,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, borderCol),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_bar_pill")
                    .clickable { onSearchExpandedChange(!state.isSearchExpanded) }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Axtar",
                        tint = accentPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = state.destination?.name ?: "Hara gedirsən?",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (state.destination != null) onSurf else onMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (state.destination != null) {
                        IconButton(
                            onClick = onClearDestination,
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("clear_destination_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Təmizlə", tint = onMuted, modifier = Modifier.size(18.dp))
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "Pin",
                            tint = GoldWarn,
                            modifier = Modifier
                                .size(22.dp)
                                .clickable { onTogglePinDropMode() }
                        )
                    }
                }
            }

            // Google Maps-Style LIVE Autocomplete Dropdown (NO static list!)
            AnimatedVisibility(visible = state.isSearchExpanded) {
                Surface(
                    color = surfaceGlass,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, borderCol),
                    shadowElevation = 10.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = state.searchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = { Text("Ünvan, küçə və ya şəhər yazın...", color = onMuted) },
                            singleLine = true,
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = null, tint = accentPrimary)
                            },
                            trailingIcon = {
                                IconButton(onClick = onSearchSubmit) {
                                    Icon(Icons.Default.Navigation, contentDescription = "Axtar", tint = accentPrimary)
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accentPrimary,
                                unfocusedBorderColor = borderCol,
                                focusedTextColor = onSurf,
                                unfocusedTextColor = onSurf
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("destination_search_input")
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TravelMode.entries.forEach { mode ->
                                val icon = when (mode) {
                                    TravelMode.CAR -> Icons.Default.DirectionsCar
                                    TravelMode.WALK -> Icons.AutoMirrored.Filled.DirectionsWalk
                                    TravelMode.BIKE -> Icons.AutoMirrored.Filled.DirectionsBike
                                }
                                FilterChip(
                                    selected = state.travelMode == mode,
                                    onClick = { onSelectTravelMode(mode) },
                                    label = { Text(mode.label, maxLines = 1, fontSize = 11.sp) },
                                    leadingIcon = {
                                        Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp))
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = accentPrimary.copy(alpha = 0.2f),
                                        selectedLabelColor = accentPrimary,
                                        selectedLeadingIconColor = accentPrimary
                                    )
                                )
                            }
                        }

                        if (state.isSearchingAddresses) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = accentPrimary, strokeWidth = 2.dp)
                                Text("Ünvanlar axtarılır...", style = MaterialTheme.typography.bodySmall, color = accentPrimary)
                            }
                        } else if (state.searchQuery.trim().length < 2) {
                            Text(
                                text = "İstənilən ünvanı yazmağa başlayın (məs: Nizami küçəsi, 28 Mall, Gəncə).",
                                style = MaterialTheme.typography.bodySmall,
                                color = onMuted,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                            )
                        } else if (state.remoteSearchResults.isEmpty()) {
                            Text(
                                text = "Nəticə tapılmadı. Daha dəqiq ünvan yazın.",
                                style = MaterialTheme.typography.bodySmall,
                                color = onMuted,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 260.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(state.remoteSearchResults, key = { it.id }) { place ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onSelectDestination(place) }
                                            .padding(horizontal = 10.dp, vertical = 10.dp)
                                    ) {
                                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = accentPrimary, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text(place.name, style = MaterialTheme.typography.titleSmall, color = onSurf, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(place.category, style = MaterialTheme.typography.bodySmall, color = onMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Live Radar / Speed Camera Warning Banner
            AnimatedVisibility(visible = state.nearbyRadarWarning != null || state.isSpeeding) {
                Surface(
                    color = CrimsonDanger,
                    shape = RoundedCornerShape(14.dp),
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Icon(Icons.Default.Speed, contentDescription = "Radar", tint = Color.White, modifier = Modifier.size(18.dp))
                        Text(
                            text = state.nearbyRadarWarning
                                ?: "SÜRƏT HƏDDİ! ${state.speedKmh} / ${state.currentSpeedLimitKmh} km/s",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
            }

            // Pin Drop Mode Banner
            AnimatedVisibility(visible = state.isPinDropMode) {
                Surface(
                    color = GoldWarn,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onTogglePinDropMode() }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = OnGoldWarn, modifier = Modifier.size(18.dp))
                            Text("Xəritədə istədiyin nöqtəyə toxun", style = MaterialTheme.typography.labelLarge, color = OnGoldWarn)
                        }
                        Text("Ləğv et", style = MaterialTheme.typography.labelLarge, color = OnGoldWarn)
                    }
                }
            }

            // Transient Status Toast Banner
            AnimatedVisibility(
                visible = state.statusBannerMessage != null && !state.isPinDropMode && state.nearbyRadarWarning == null && !state.isSpeeding
            ) {
                Surface(
                    color = surfaceGlass,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, accentPrimary.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = state.statusBannerMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = accentPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // RIGHT: Sleek Compact ICON-ONLY Floating Action Rail (keeps map wide open!)
        IconActionRail(
            isDarkTheme = state.isDarkTheme,
            themeMode = state.themeMode,
            isPinDropMode = state.isPinDropMode,
            hasUnreadAlert = state.hasUnreadAlert,
            activeCrashCount = state.activeCrashCount,
            surfaceColor = surfaceGlass,
            iconTint = onSurf,
            borderColor = borderCol,
            onOpenSheet = onOpenSheet,
            onCycleTheme = onCycleThemeMode,
            onTogglePin = onTogglePinDropMode,
            onRecenter = {
                if (!state.locationPermissionGranted) onRequestLocation()
                onRecenter()
            },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp, top = 76.dp, bottom = 88.dp)
        )

        // BOTTOM: Compact Bar by Default — Tap Info Icon to Expand Telemetry & Routes!
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, bottom = bottomInset + 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Expandable Detailed Telemetry & Route Info Panel
            AnimatedVisibility(visible = state.isTelemetryExpanded || state.routes.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.destination != null && state.liveRouteConditionsNote != null) {
                        Surface(
                            color = surfaceGlass,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, accentPrimary.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = state.liveRouteConditionsNote,
                                style = MaterialTheme.typography.labelMedium,
                                color = accentPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }

                    if (state.routes.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp)
                        ) {
                            items(state.routes, key = { it.id }) { route ->
                                RouteSelectorCard(
                                    route = route,
                                    selected = route.id == state.selectedRouteId,
                                    surfaceBg = surfaceGlass,
                                    textCol = onSurf,
                                    mutedCol = onMuted,
                                    borderCol = borderCol,
                                    onClick = { onSelectRoute(route.id) }
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = state.isTelemetryExpanded) {
                        Surface(
                            color = surfaceGlass,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, borderCol),
                            shadowElevation = 6.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    TelemetryTile("MƏSAFƏ", String.format(Locale.US, "%.1f", state.distanceKm), "km", onSurf, surfaceVar, onMuted, Modifier.weight(1f))
                                    TelemetryTile("VAXT", formatDurationShort(state.elapsedSec), "dəq", onSurf, surfaceVar, onMuted, Modifier.weight(1f))
                                    TelemetryTile("GPS", if (state.hasGpsFix) "±${state.gpsAccuracyM}" else "OK", "m", accentPrimary, surfaceVar, onMuted, Modifier.weight(1f))
                                    TelemetryTile(
                                        "RİSK",
                                        "${state.risk.score}",
                                        state.risk.level,
                                        when {
                                            state.risk.score < 35 -> MintSafe
                                            state.risk.score < 65 -> GoldWarn
                                            else -> CrimsonDanger
                                        },
                                        surfaceVar,
                                        onMuted,
                                        Modifier.weight(1f)
                                    )
                                }

                                val route = state.selectedRoute
                                if (route != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(surfaceVar)
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        Icon(Icons.Default.TurnRight, contentDescription = null, tint = accentPrimary, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            "${route.nextTurn} (${route.turnDistanceM} m)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = onSurf,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text("${route.durationMin} dəq", style = MaterialTheme.typography.labelLarge, color = GoldWarn)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Inline Hazard Picker
            AnimatedVisibility(visible = state.isHazardPickerOpen) {
                Surface(
                    color = surfaceGlass,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, GoldWarn.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .padding(8.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HAZARD_TYPES.forEach { type ->
                            Surface(
                                color = surfaceVar,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, borderCol),
                                modifier = Modifier.clickable { onReportHazard(type) }
                            ) {
                                Text(
                                    type,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = onSurf,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Minimal Compact Bottom Dock
            Surface(
                color = surfaceGlass,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, borderCol),
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    // Speed Limit Sign Badge
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable { onToggleTelemetryExpanded() }
                    ) {
                        Surface(
                            color = Color.Transparent,
                            shape = CircleShape,
                            border = BorderStroke(3.dp, CrimsonDanger),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    "${state.currentSpeedLimitKmh}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onToggleTracking,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.isTracking) CrimsonDanger else MintSafe,
                            contentColor = if (state.isTracking) Color.White else OnMintSafe
                        ),
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("tracking_toggle_button")
                    ) {
                        Icon(if (state.isTracking) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (state.isTracking) "DAYAN" else "BAŞLA", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }

                    Button(
                        onClick = onStartNavigation,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldWarn, contentColor = OnGoldWarn),
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(42.dp)
                            .testTag("start_navigation_button")
                    ) {
                        Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("NAVİQASİYA", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }

                    IconButton(
                        onClick = onToggleHazardPicker,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(surfaceVar)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Bildir", tint = GoldWarn, modifier = Modifier.size(20.dp))
                    }

                    IconButton(
                        onClick = onToggleTelemetryExpanded,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (state.isTelemetryExpanded) accentPrimary.copy(alpha = 0.22f) else surfaceVar)
                            .testTag("telemetry_toggle_button")
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = "Məlumat",
                            tint = if (state.isTelemetryExpanded) accentPrimary else onSurf,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IconActionRail(
    isDarkTheme: Boolean,
    themeMode: ThemeMode,
    isPinDropMode: Boolean,
    hasUnreadAlert: Boolean,
    activeCrashCount: Int,
    surfaceColor: Color,
    iconTint: Color,
    borderColor: Color,
    onOpenSheet: (ActiveSheet) -> Unit,
    onCycleTheme: () -> Unit,
    onTogglePin: () -> Unit,
    onRecenter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulse = rememberInfiniteTransition(label = "sos_pulse")
    val ringAlpha by pulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "sos_alpha"
    )
    val themeIcon = when (themeMode) {
        ThemeMode.AUTO -> Icons.Default.BrightnessAuto
        ThemeMode.DAY -> Icons.Default.LightMode
        ThemeMode.NIGHT -> Icons.Default.DarkMode
    }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        RoundIconFab(Icons.Default.Sos, "SOS", CrimsonDanger, Color.White, borderColor = CrimsonDanger.copy(alpha = ringAlpha), tag = "fab_sos") {
            onOpenSheet(ActiveSheet.SOS)
        }
        RoundIconFab(Icons.Default.Warning, "Qəzalar", surfaceColor, GoldWarn, badgeCount = activeCrashCount, borderColor = borderColor, tag = "fab_crash") {
            onOpenSheet(ActiveSheet.CRASH)
        }
        RoundIconFab(Icons.Default.Layers, "Qatlar", surfaceColor, iconTint, borderColor = borderColor, tag = "fab_layers") {
            onOpenSheet(ActiveSheet.LAYERS)
        }
        RoundIconFab(Icons.Default.History, "Tarixçə", surfaceColor, iconTint, borderColor = borderColor, tag = "fab_history") {
            onOpenSheet(ActiveSheet.HISTORY)
        }
        RoundIconFab(Icons.Default.Notifications, "Xəbərdarlıq", surfaceColor, iconTint, showDot = hasUnreadAlert, borderColor = borderColor, tag = "fab_alerts") {
            onOpenSheet(ActiveSheet.ALERTS)
        }
        RoundIconFab(Icons.Default.AutoAwesome, "AI", MintSafe.copy(alpha = if (isDarkTheme) 0.24f else 0.18f), MintSafe, borderColor = MintSafe.copy(alpha = 0.6f), tag = "fab_ai") {
            onOpenSheet(ActiveSheet.AI)
        }
        RoundIconFab(Icons.Default.CalendarMonth, "Plan", surfaceColor, iconTint, borderColor = borderColor, tag = "fab_plan") {
            onOpenSheet(ActiveSheet.PLAN)
        }
        RoundIconFab(themeIcon, "Tema", surfaceColor, GoldWarn, borderColor = borderColor, tag = "fab_theme") {
            onCycleTheme()
        }
        RoundIconFab(Icons.Default.LocationOn, "Pin Qoy", if (isPinDropMode) GoldWarn else surfaceColor, if (isPinDropMode) OnGoldWarn else GoldWarn, borderColor = borderColor, tag = "fab_pin") {
            onTogglePin()
        }
        RoundIconFab(Icons.Default.MyLocation, "Mənim Yerim", surfaceColor, BlueInfo, borderColor = borderColor, tag = "fab_recenter") {
            onRecenter()
        }
    }
}

@Composable
private fun RoundIconFab(
    icon: ImageVector,
    contentDesc: String,
    bg: Color,
    tint: Color,
    borderColor: Color,
    badgeCount: Int = 0,
    showDot: Boolean = false,
    tag: String,
    onClick: () -> Unit
) {
    Box {
        Surface(
            color = bg,
            shape = CircleShape,
            border = BorderStroke(1.2.dp, borderColor),
            shadowElevation = 4.dp,
            modifier = Modifier
                .size(42.dp)
                .testTag(tag)
                .clickable(onClick = onClick)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = contentDesc, tint = tint, modifier = Modifier.size(20.dp))
            }
        }
        if (showDot || badgeCount > 0) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(if (badgeCount > 0) 15.dp else 9.dp)
                    .clip(CircleShape)
                    .background(CrimsonDanger)
            ) {
                if (badgeCount > 0) {
                    Text("$badgeCount", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun TelemetryTile(
    label: String,
    value: String,
    unit: String,
    accent: Color,
    bg: Color,
    muted: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp)
        ) {
            Text(label, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = muted, maxLines = 1)
            Text(value, style = MaterialTheme.typography.titleSmall, color = accent, maxLines = 1)
            Text(unit, fontSize = 8.sp, color = muted, maxLines = 1)
        }
    }
}

@Composable
private fun RouteSelectorCard(
    route: RouteOption,
    selected: Boolean,
    surfaceBg: Color,
    textCol: Color,
    mutedCol: Color,
    borderCol: Color,
    onClick: () -> Unit
) {
    Surface(
        color = surfaceBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) route.color else borderCol),
        modifier = Modifier
            .width(152.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(route.color))
                Text(route.title, style = MaterialTheme.typography.titleSmall, color = textCol, maxLines = 1)
            }
            Text(
                "${route.durationMin} dəq • ${String.format(Locale.US, "%.1f", route.distanceKm)} km",
                style = MaterialTheme.typography.labelLarge,
                color = route.color
            )
            Text(route.subtitle, style = MaterialTheme.typography.bodySmall, color = mutedCol, maxLines = 1)
        }
    }
}

fun formatDurationShort(totalSec: Int): String {
    val m = totalSec / 60
    val s = totalSec % 60
    return String.format(Locale.US, "%02d:%02d", m, s)
}
