package com.example.ui.sheets

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.TripEntity
import com.example.data.haversineKm
import com.example.ui.theme.BlueInfo
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.GoldWarn
import com.example.ui.theme.MidnightBorder
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.MidnightSurface2
import com.example.ui.theme.MintSafe
import com.example.ui.theme.OnMintSafe
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.viewmodel.SafeRouteUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SosSheetContent(
    state: SafeRouteUiState,
    onSubmitCrash: (type: String, location: String) -> Unit,
    onTriggerTestCountdown: () -> Unit
) {
    val context = LocalContext.current
    val types = listOf("Yol qəzası", "Avtomobil nasazlığı", "Tibb köməyi", "Yanğın")
    var selectedType by remember { mutableStateOf(types.first()) }
    var locationText by remember { mutableStateOf(state.selectedPlace.name) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("SOS / Qəza Bildirişi", style = MaterialTheme.typography.headlineMedium, color = CrimsonDanger)
        Text("Təcili hallarda dərhal xidmətlərə zəng edin və ya yaxınlıqdakı sürücülərə bildiriş göndərin.", style = MaterialTheme.typography.bodyMedium, color = TextMuted)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EmergencyDialButton("102 Polis", "102", BlueInfo, Modifier.weight(1f)) {
                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:102")))
            }
            EmergencyDialButton("103 Təcili", "103", CrimsonDanger, Modifier.weight(1f)) {
                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:103")))
            }
            EmergencyDialButton("101 Yanğın", "101", GoldWarn, Modifier.weight(1f)) {
                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:101")))
            }
        }

        Text("Hadisə növü", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            types.forEach { t ->
                FilterChip(
                    selected = selectedType == t,
                    onClick = { selectedType = t },
                    label = { Text(t) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CrimsonDanger.copy(alpha = 0.22f),
                        selectedLabelColor = CrimsonDanger
                    )
                )
            }
        }

        OutlinedTextField(
            value = locationText,
            onValueChange = { locationText = it },
            label = { Text("Məkan") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CrimsonDanger,
                unfocusedBorderColor = MidnightBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = { onSubmitCrash(selectedType, locationText) },
            colors = ButtonDefaults.buttonColors(containerColor = CrimsonDanger, contentColor = Color.White),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text("Hamıya Göndər", style = MaterialTheme.typography.labelLarge)
        }

        OutlinedButton(
            onClick = onTriggerTestCountdown,
            border = BorderStroke(1.dp, GoldWarn.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = GoldWarn, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Qəzanı Test Et (10 san gerisayım)", color = GoldWarn)
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun EmergencyDialButton(
    label: String,
    number: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = accent.copy(alpha = 0.16f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
        modifier = modifier.height(58.dp).clickable(onClick = onClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Default.Call, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
            Text(number, style = MaterialTheme.typography.labelLarge, color = accent)
        }
    }
}

@Composable
fun CrashHistorySheetContent(
    state: SafeRouteUiState,
    onHelpOnCrash: (Long) -> Unit,
    onMarkCleared: (Long) -> Unit,
    onOpenSos: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Qəza Tarixçəsi", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            OutlinedButton(onClick = onOpenSos, shape = RoundedCornerShape(10.dp)) {
                Text("Bildir", color = CrimsonDanger)
            }
        }
        Text("3 km radiusda aktiv qəzalar dərhal vurğulanır.", style = MaterialTheme.typography.bodySmall, color = TextMuted)

        if (state.crashes.isEmpty()) {
            Surface(
                color = MidnightSurface2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Hazırda qeydə alınmış qəza yoxdur. Yollar sakitdir.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MintSafe,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            state.crashes.forEach { crash ->
                val distKm = haversineKm(state.currentLat, state.currentLon, crash.lat, crash.lon)
                val isNearby = distKm <= 3.0
                val isActive = crash.status == "Davam edir"
                Surface(
                    color = MidnightSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.dp,
                        when {
                            isActive && isNearby -> CrimsonDanger
                            isActive -> GoldWarn.copy(alpha = 0.6f)
                            else -> MintSafe.copy(alpha = 0.4f)
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(crash.type, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                crash.status,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isActive) CrimsonDanger else MintSafe
                            )
                        }
                        Text(
                            "${crash.location} • ${String.format(Locale.US, "%.1f", distKm)} km",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                        if (isActive) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onHelpOnCrash(crash.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = BlueInfo, contentColor = Color.White),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Köməyə gedirəm (${crash.helperCount})", style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = { onMarkCleared(crash.id) },
                                    border = BorderStroke(1.dp, MintSafe),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MintSafe, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Təmizləndi", color = MintSafe, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun HistorySheetContent(
    trips: List<TripEntity>,
    onDeleteTrip: (Long) -> Unit,
    onClearAll: () -> Unit
) {
    var modeFilter by remember { mutableStateOf("Hamısı") }
    val modes = listOf("Hamısı", "Avtomobil", "Piyada", "Velosiped")
    val filtered = trips.filter { modeFilter == "Hamısı" || it.modeName == modeFilter }
    val dayFmt = remember { SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Səfər Tarixçəsi", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("72 saatlıq avtomatik saxlama", style = MaterialTheme.typography.bodySmall, color = TextMuted)
            }
            if (trips.isNotEmpty()) {
                OutlinedButton(onClick = onClearAll, border = BorderStroke(1.dp, CrimsonDanger.copy(alpha = 0.6f))) {
                    Text("Hamısını təmizlə", color = CrimsonDanger, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            modes.forEach { m ->
                FilterChip(
                    selected = modeFilter == m,
                    onClick = { modeFilter = m },
                    label = { Text(m) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MintSafe.copy(alpha = 0.22f),
                        selectedLabelColor = MintSafe
                    )
                )
            }
        }

        if (filtered.isEmpty()) {
            Surface(color = MidnightSurface2, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Bu filtr üzrə son 72 saatda səfər yoxdur.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            filtered.forEach { trip ->
                val dayGroup = tripDayGroup(trip.timestampMs)
                Surface(
                    color = MidnightSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MidnightBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("$dayGroup • ${trip.destinationName}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                "${trip.modeName} • ${String.format(Locale.US, "%.1f", trip.distanceKm)} km • Max ${trip.maxSpeedKmh} km/s",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                            Text(
                                "${dayFmt.format(Date(trip.timestampMs))} • Risk: ${trip.riskScore}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MintSafe
                            )
                        }
                        IconButton(onClick = { onDeleteTrip(trip.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Sil", tint = CrimsonDanger)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

private fun tripDayGroup(tsMs: Long): String {
    val diffHours = (System.currentTimeMillis() - tsMs) / (1000 * 60 * 60)
    return when {
        diffHours < 24 -> "Bu gün"
        diffHours < 48 -> "Dünən"
        else -> "2 gün əvvəl"
    }
}

@Composable
fun AlertsSheetContent(
    state: SafeRouteUiState,
    onRequestNotificationPermission: () -> Unit,
    onSendTestNotification: () -> Unit,
    onSpeakAllAlerts: () -> Unit,
    onToggleBanner: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Xəbərdarlıqlar və Bildirişlər", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    if (!state.notificationPermissionGranted) onRequestNotificationPermission()
                    else onSendTestNotification()
                },
                colors = ButtonDefaults.buttonColors(containerColor = MintSafe, contentColor = OnMintSafe),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Test Bildirişi", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onSpeakAllAlerts,
                border = BorderStroke(1.dp, BlueInfo),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.VolumeUp, contentDescription = null, tint = BlueInfo, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Səsli Oxu", color = BlueInfo, style = MaterialTheme.typography.labelLarge)
            }
        }

        Surface(
            color = MidnightSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MidnightBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text("Xəbərdarlıq banneri", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Switch(
                    checked = state.alertSettings.bannerEnabled,
                    onCheckedChange = onToggleBanner
                )
            }
        }

        state.notificationLogs.forEach { item ->
            val accent = when (item.severity) {
                "Kritik" -> CrimsonDanger
                "Orta" -> GoldWarn
                else -> BlueInfo
            }
            Surface(
                color = MidnightSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall, color = accent)
                        Text(item.timeLabel, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                    Text(item.body, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
