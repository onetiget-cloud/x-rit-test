package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.data.AlertSettings
import com.example.data.TripPlanEntity
import com.example.data.VehicleProfile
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

@Composable
fun AiSheetContent(
    state: SafeRouteUiState,
    onRefreshAnalysis: () -> Unit,
    onSpeakAnalysis: () -> Unit,
    onUpdateSettings: ((AlertSettings) -> AlertSettings) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MintSafe)
            Text("Ağıllı Risk Analizi", style = MaterialTheme.typography.headlineMedium, color = MintSafe)
        }

        Surface(
            color = MidnightSurface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MintSafe.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(state.aiAnalysisText, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onRefreshAnalysis,
                        colors = ButtonDefaults.buttonColors(containerColor = MintSafe, contentColor = OnMintSafe),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Analizi Yenilə")
                    }
                    OutlinedButton(
                        onClick = onSpeakAnalysis,
                        border = BorderStroke(1.dp, BlueInfo),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.VolumeUp, contentDescription = null, tint = BlueInfo, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Səsli Dinlə", color = BlueInfo)
                    }
                }
            }
        }

        Text("Risk Faktorları", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        state.risk.factors.forEach { factor ->
            Surface(
                color = MidnightSurface2,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("• $factor", style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.padding(10.dp))
            }
        }

        Text("Xəbərdarlıq Hədləri", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Surface(
            color = MidnightSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MidnightBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Külək həddi: ${state.alertSettings.windThresholdMs} m/s", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                Slider(
                    value = state.alertSettings.windThresholdMs.toFloat(),
                    onValueChange = { v -> onUpdateSettings { it.copy(windThresholdMs = v.toInt()) } },
                    valueRange = 8f..25f
                )
                Text("Yağış həddi: ${state.alertSettings.rainThresholdMm} mm/saat", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                Slider(
                    value = state.alertSettings.rainThresholdMm.toFloat(),
                    onValueChange = { v -> onUpdateSettings { it.copy(rainThresholdMm = v.toInt()) } },
                    valueRange = 1f..15f
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Səsli xəbərdarlıqlar (TTS)", color = TextPrimary)
                    Switch(
                        checked = state.alertSettings.voiceEnabled,
                        onCheckedChange = { enabled -> onUpdateSettings { it.copy(voiceEnabled = enabled) } }
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun PlanSheetContent(
    plans: List<TripPlanEntity>,
    onAddPlan: (destination: String, departureTime: String) -> Unit,
    onCheckPlan: (TripPlanEntity) -> Unit,
    onDeletePlan: (Long) -> Unit
) {
    val destinations = listOf("Binə", "Əhmədli", "Zığ", "28 May", "Aeroport")
    val times = listOf("08:00", "09:30", "13:00", "18:30", "21:00")
    var selectedDest by remember { mutableStateOf(destinations.first()) }
    var selectedTime by remember { mutableStateOf(times[3]) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Səfər Planlayıcısı", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)

        Text("İstiqamət", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            destinations.forEach { d ->
                FilterChip(
                    selected = selectedDest == d,
                    onClick = { selectedDest = d },
                    label = { Text(d) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MintSafe.copy(alpha = 0.22f),
                        selectedLabelColor = MintSafe
                    )
                )
            }
        }

        Text("Yola çıxış vaxtı", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            times.forEach { t ->
                FilterChip(
                    selected = selectedTime == t,
                    onClick = { selectedTime = t },
                    label = { Text(t) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GoldWarn.copy(alpha = 0.22f),
                        selectedLabelColor = GoldWarn
                    )
                )
            }
        }

        Button(
            onClick = { onAddPlan(selectedDest, selectedTime) },
            colors = ButtonDefaults.buttonColors(containerColor = MintSafe, contentColor = OnMintSafe),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text("Xəbərdarlığı Qur ($selectedDest • $selectedTime)", style = MaterialTheme.typography.labelLarge)
        }

        Text("Yadda saxlanılmış planlar", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        if (plans.isEmpty()) {
            Surface(color = MidnightSurface2, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Text("Hələ plan əlavə edilməyib.", color = TextMuted, modifier = Modifier.padding(14.dp))
            }
        } else {
            plans.forEach { p ->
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${p.destinationName} • ${p.departureTime}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(p.statusNote, style = MaterialTheme.typography.bodySmall, color = MintSafe)
                        }
                        OutlinedButton(onClick = { onCheckPlan(p) }) {
                            Text("Yoxla", color = GoldWarn, style = MaterialTheme.typography.labelMedium)
                        }
                        IconButton(onClick = { onDeletePlan(p.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Sil", tint = CrimsonDanger)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun LayersSheetContent(
    state: SafeRouteUiState,
    onToggleLayer: (String) -> Unit,
    onSelectVehicleProfile: (VehicleProfile) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Xəritə Qatları və Risk", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)

        // Circular Risk Gauge
        Surface(
            color = MidnightSurface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MidnightBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                val gaugeColor = when {
                    state.risk.score < 35 -> MintSafe
                    state.risk.score < 65 -> GoldWarn
                    else -> CrimsonDanger
                }
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(84.dp)) {
                    Canvas(modifier = Modifier.size(84.dp)) {
                        drawArc(
                            color = MidnightSurface2,
                            startAngle = 135f,
                            sweepAngle = 270f,
                            useCenter = false,
                            style = Stroke(width = 12f, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = gaugeColor,
                            startAngle = 135f,
                            sweepAngle = 270f * (state.risk.score / 100f),
                            useCenter = false,
                            style = Stroke(width = 12f, cap = StrokeCap.Round)
                        )
                    }
                    Text("${state.risk.score}", style = MaterialTheme.typography.headlineMedium, color = gaugeColor)
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Risk Səviyyəsi: ${state.risk.level}", style = MaterialTheme.typography.titleMedium, color = gaugeColor)
                    Text(state.risk.summary, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
            }
        }

        Text("Nəqliyyat Profili", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            VehicleProfile.entries.forEach { profile ->
                FilterChip(
                    selected = state.vehicleProfile == profile,
                    onClick = { onSelectVehicleProfile(profile) },
                    label = { Text(profile.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MintSafe.copy(alpha = 0.22f),
                        selectedLabelColor = MintSafe
                    )
                )
            }
        }

        Text("Aktiv Qatlar", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        LayerSwitchRow("Tıxac xətləri", state.layers.traffic) { onToggleLayer("traffic") }
        LayerSwitchRow("Hava radarı", state.layers.weatherRadar) { onToggleLayer("radar") }
        LayerSwitchRow("Külək axınları", state.layers.wind) { onToggleLayer("wind") }
        LayerSwitchRow("Təhlükə markerləri", state.layers.hazards) { onToggleLayer("hazards") }
        LayerSwitchRow("Sürət kameraları", state.layers.cameras) { onToggleLayer("cameras") }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun LayerSwitchRow(label: String, checked: Boolean, onToggle: () -> Unit) {
    Surface(
        color = MidnightSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MidnightBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
            Switch(checked = checked, onCheckedChange = { onToggle() })
        }
    }
}

@Composable
fun InstallSheetContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.InstallMobile, contentDescription = null, tint = MintSafe)
            Text("SafeRoute Haqqında", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        }
        Text(
            "SafeRoute artıq native Android tətbiqi kimi quraşdırılıb. Sürətli giriş üçün ikonu telefonun əsas ekranına yerləşdirin.",
            style = MaterialTheme.typography.bodyLarge,
            color = TextMuted
        )
        Surface(
            color = MidnightSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MidnightBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Versiya: 1.0 (Midnight Edition)", style = MaterialTheme.typography.titleSmall, color = MintSafe)
                Text("• Real GPS və akselerometr qəza aşkarlanması", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                Text("• Oflayn yerli tarixçə (72 saat)", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                Text("• Səsli sürücü xəbərdarlıqları (TTS)", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
