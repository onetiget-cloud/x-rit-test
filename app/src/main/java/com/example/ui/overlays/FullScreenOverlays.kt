package com.example.ui.overlays

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TurnRight
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BlueInfo
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.GoldWarn
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.MidnightBorder
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.MidnightSurface2
import com.example.ui.theme.MintSafe
import com.example.ui.theme.OnMintSafe
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.viewmodel.SafeRouteUiState
import java.util.Locale

@Composable
fun CrashCountdownOverlay(
    secondsLeft: Int,
    onCancel: () -> Unit,
    onSendSosNow: () -> Unit
) {
    val context = LocalContext.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF025060D))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Icon(
                Icons.Default.Warning,
                contentDescription = "Qəza aşkarlandı",
                tint = CrimsonDanger,
                modifier = Modifier.size(64.dp)
            )
            Text(
                "QƏZA AŞKARLANDI!",
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White
            )
            Text(
                "Yaxşısan?",
                style = MaterialTheme.typography.headlineMedium,
                color = GoldWarn
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(130.dp)
                    .clip(CircleShape)
                    .background(CrimsonDanger.copy(alpha = 0.25f))
            ) {
                Text(
                    "$secondsLeft",
                    fontSize = 58.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            Text(
                "Gerisayım bitdikdə SOS bildirişi göndəriləcək.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )

            Button(
                onClick = onCancel,
                colors = ButtonDefaults.buttonColors(containerColor = MintSafe, contentColor = OnMintSafe),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                Text("Yaxşıyam — Ləğv et", style = MaterialTheme.typography.titleMedium)
            }

            Button(
                onClick = onSendSosNow,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonDanger, contentColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                Text("Kömək lazımdır — SOS", style = MaterialTheme.typography.titleMedium)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("102" to BlueInfo, "103" to CrimsonDanger, "101" to GoldWarn).forEach { (num, color) ->
                    Surface(
                        color = color.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, color),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$num")))
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Default.Call, contentDescription = num, tint = color, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(num, color = color, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DriverModeOverlay(
    state: SafeRouteUiState,
    onToggle3D: () -> Unit,
    onAcceptAltRoute: () -> Unit,
    onDismissAltRoute: () -> Unit,
    onSpeakInstruction: () -> Unit,
    onSpeakWindWarning: () -> Unit,
    onExit: () -> Unit,
    onStopAndSave: () -> Unit
) {
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val route = state.selectedRoute
    val totalKm = (route?.distanceKm ?: 5.0).coerceAtLeast(1.0)
    val progress = (state.distanceKm / totalKm).toFloat().coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = topInset + 10.dp, bottom = bottomInset + 12.dp, start = 12.dp, end = 12.dp)
    ) {
        // Top Floating Turn Banner + 3D/2D Toggle + Auto Alt-Route Suggestion
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = Color(0xEA0B1530),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MintSafe.copy(alpha = 0.65f)),
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(
                        Icons.Default.TurnRight,
                        contentDescription = null,
                        tint = MintSafe,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${route?.turnDistanceM ?: 400} m sonra • ${state.destination?.name ?: "Bakı"}",
                            style = MaterialTheme.typography.labelLarge,
                            color = GoldWarn
                        )
                        Text(
                            route?.nextTurn ?: "Marşrut üzrə düz davam et",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                    Surface(
                        color = if (state.isNav3D) MintSafe else MidnightSurface2,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MintSafe.copy(alpha = 0.7f)),
                        modifier = Modifier.clickable { onToggle3D() }
                    ) {
                        Text(
                            text = if (state.isNav3D) "3D" else "2D",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (state.isNav3D) OnMintSafe else MintSafe,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    IconButton(
                        onClick = onExit,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MidnightSurface2)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Bağla", tint = TextPrimary)
                    }
                }
            }

            // Live traffic status pill
            Surface(
                color = Color(0xD90B1530),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, MidnightBorder)
            ) {
                Text(
                    text = state.trafficStatusLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldWarn,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }

            // Waze-style automatic alternative route suggestion card
            val alt = state.altRouteSuggestion
            if (alt != null) {
                Surface(
                    color = Color(0xF00B2622),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, MintSafe),
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Alternativ yol: ${alt.routeTitle}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MintSafe
                            )
                            Text(
                                alt.reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                        Button(
                            onClick = onAcceptAltRoute,
                            colors = ButtonDefaults.buttonColors(containerColor = MintSafe, contentColor = OnMintSafe),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Keç", style = MaterialTheme.typography.labelLarge)
                        }
                        IconButton(onClick = onDismissAltRoute, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Bağla", tint = TextMuted)
                        }
                    }
                }
            }
        }

        // Bottom Compact Floating Navigation Dock (keeps center map & glowing trajectory wide open)
        Surface(
            color = Color(0xEA0B1530),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, MidnightBorder),
            shadowElevation = 10.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "${state.speedKmh}",
                            fontSize = 38.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (state.speedKmh > 60) CrimsonDanger else MintSafe
                        )
                        Text("km/s", style = MaterialTheme.typography.bodySmall, color = TextMuted, modifier = Modifier.padding(bottom = 6.dp))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${route?.durationMin ?: 10} dəq", style = MaterialTheme.typography.titleLarge, color = GoldWarn)
                        Text("ETA", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            "${String.format(Locale.US, "%.1f", (totalKm - state.distanceKm).coerceAtLeast(0.0))} km",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text("Qalan", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                }

                LinearProgressIndicator(
                    progress = { progress },
                    color = MintSafe,
                    trackColor = MidnightSurface2,
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp))
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onSpeakInstruction,
                        border = BorderStroke(1.dp, BlueInfo),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        Icon(Icons.Default.VolumeUp, contentDescription = null, tint = BlueInfo, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Təlimat", color = BlueInfo, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onSpeakWindWarning,
                        border = BorderStroke(1.dp, GoldWarn),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = GoldWarn, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Külək", color = GoldWarn, style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = onStopAndSave,
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonDanger, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.1f).height(44.dp)
                    ) {
                        Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("DAYANDIR", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
