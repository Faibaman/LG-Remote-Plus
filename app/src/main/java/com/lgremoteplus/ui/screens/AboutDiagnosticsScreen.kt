package com.lgremoteplus.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.lgremoteplus.BuildConfig
import com.lgremoteplus.data.DiagnosticLevel
import com.lgremoteplus.data.DiagnosticsEvent
import com.lgremoteplus.data.PortProbeResult
import com.lgremoteplus.ui.components.DarkCard
import com.lgremoteplus.ui.components.SectionHeader
import com.lgremoteplus.ui.theme.AccentCrimson
import com.lgremoteplus.ui.theme.AmoledBlack
import com.lgremoteplus.ui.theme.BorderSubtle
import com.lgremoteplus.ui.theme.StatusConnected
import com.lgremoteplus.ui.theme.StatusError
import com.lgremoteplus.ui.theme.StatusPending
import com.lgremoteplus.ui.theme.SurfaceElevated
import com.lgremoteplus.ui.theme.TextMuted
import com.lgremoteplus.ui.theme.TextPrimary
import com.lgremoteplus.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AboutDiagnosticsScreen(
    activeHost: String?,
    localIp: String?,
    isWifiConnected: Boolean,
    probeResults: List<PortProbeResult>,
    isProbing: Boolean,
    diagnostics: List<DiagnosticsEvent>,
    onProbeHost: (String) -> Unit,
    onClearDiagnostics: () -> Unit,
    onBack: () -> Unit
) {
    var probeTarget by remember(activeHost) { mutableStateOf(activeHost.orEmpty()) }
    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .safeDrawingPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Text("About & Diagnostics", style = MaterialTheme.typography.headlineMedium)
            }
            IconButton(onClick = onClearDiagnostics) {
                Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear diagnostics log", tint = TextSecondary)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                DarkCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("LG Remote+ v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Open-source MIT-licensed Android controller for LG webOS Smart TVs using the local SSAP WebSocket protocol.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "GitHub: github.com/Faibaman/LG-Remote-Plus",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Text(
                            "Note: Protocol behavior is tested via automated mock WebSocket suites. Physical TV hardware testing has not been performed in this build environment.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StatusPending
                        )
                    }
                }
            }

            item {
                DarkCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Compatibility & NetCast Note", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "• Supported protocol: LG webOS SSAP over WSS (port 3001) and WS (port 3000), plus Pointer Input Socket for D-pad/OK/Back/Home/Menu.\n" +
                                "• Older LG NetCast TVs (pre-2014) use a different HTTP/XML ROAP protocol and are NOT supported by this release.\n" +
                                "• Wake-on-LAN requires your TV's MAC address and \"Turn On via Wi-Fi\" / \"Mobile TV On\" enabled on the TV.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Network Diagnostics",
                    subtitle = "Wi-Fi: ${if (isWifiConnected) "Connected" else "Disconnected"} • Phone IP: ${localIp ?: "N/A"}"
                )
            }

            item {
                DarkCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.NetworkCheck, contentDescription = null, tint = AccentCrimson)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Port Reachability Probe", style = MaterialTheme.typography.titleMedium)
                        }
                        OutlinedTextField(
                            value = probeTarget,
                            onValueChange = { probeTarget = it },
                            label = { Text("TV IP Address") },
                            placeholder = { Text("192.168.1.50") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AccentCrimson,
                                unfocusedBorderColor = BorderSubtle,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )
                        Button(
                            onClick = { onProbeHost(probeTarget) },
                            enabled = !isProbing && probeTarget.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentCrimson)
                        ) {
                            if (isProbing) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = TextPrimary)
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text("Test Ports 3001 / 3000 / 1900")
                        }
                        probeResults.forEach { result ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("TCP ${result.port}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                                Text(
                                    result.detail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (result.reachable) StatusConnected else StatusError
                                )
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Sanitized Protocol Log",
                    subtitle = "Client keys and pointer socket tokens are automatically redacted."
                )
            }

            if (diagnostics.isEmpty()) {
                item {
                    DarkCard {
                        Text(
                            "No events recorded yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(diagnostics) { event ->
                    val badgeColor = when (event.level) {
                        DiagnosticLevel.INFO -> StatusConnected
                        DiagnosticLevel.WARN -> StatusPending
                        DiagnosticLevel.ERROR -> StatusError
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SurfaceElevated,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${event.tag} • ${event.level.name}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeColor
                                )
                                Text(
                                    text = timeFormatter.format(Date(event.timestampMs)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = event.message,
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
