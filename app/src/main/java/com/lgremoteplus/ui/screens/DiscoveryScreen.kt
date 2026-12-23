package com.lgremoteplus.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.lgremoteplus.data.ConnectionState
import com.lgremoteplus.data.PairedTv
import com.lgremoteplus.data.TvDevice
import com.lgremoteplus.ui.components.ConnectionStatusPill
import com.lgremoteplus.ui.components.DarkCard
import com.lgremoteplus.ui.components.FeedbackBanner
import com.lgremoteplus.ui.components.SectionHeader
import com.lgremoteplus.ui.theme.AccentCrimson
import com.lgremoteplus.ui.theme.AccentCrimsonSoft
import com.lgremoteplus.ui.theme.AmoledBlack
import com.lgremoteplus.ui.theme.BorderSubtle
import com.lgremoteplus.ui.theme.StatusConnected
import com.lgremoteplus.ui.theme.StatusConnectedSoft
import com.lgremoteplus.ui.theme.StatusPending
import com.lgremoteplus.ui.theme.SurfaceCard
import com.lgremoteplus.ui.theme.SurfaceElevated
import com.lgremoteplus.ui.theme.TextMuted
import com.lgremoteplus.ui.theme.TextPrimary
import com.lgremoteplus.ui.theme.TextSecondary

@Composable
fun DiscoveryScreen(
    discoveredDevices: List<TvDevice>,
    pairedTvs: List<PairedTv>,
    isScanning: Boolean,
    isWifiConnected: Boolean,
    localIp: String?,
    connectionState: ConnectionState,
    bannerMessage: String?,
    isErrorBanner: Boolean,
    onDismissBanner: () -> Unit,
    onScan: () -> Unit,
    onAddManualTv: (String, String?) -> Unit,
    onSelectDiscoveredTv: (TvDevice) -> Unit,
    onConnectSavedTv: (PairedTv) -> Unit,
    onOpenAbout: () -> Unit
) {
    var manualIp by remember { mutableStateOf("") }
    var manualName by remember { mutableStateOf("") }
    var showManualForm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (discoveredDevices.isEmpty() && isWifiConnected) {
            onScan()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .safeDrawingPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "Find LG TV", style = MaterialTheme.typography.headlineMedium)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                        contentDescription = null,
                        tint = if (isWifiConnected) StatusConnected else StatusPending,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isWifiConnected) {
                            localIp?.let { "Wi-Fi • $it" } ?: "Wi-Fi connected"
                        } else {
                            "No Wi-Fi detected"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                ConnectionStatusPill(connectionState = connectionState)
                IconButton(onClick = onOpenAbout) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "About and diagnostics",
                        tint = TextSecondary
                    )
                }
            }
        }

        FeedbackBanner(
            message = bannerMessage,
            isError = isErrorBanner,
            onDismiss = onDismissBanner,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Actions row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onScan,
                        enabled = !isScanning,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentCrimson)
                    ) {
                        if (isScanning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Scanning…")
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Scan Network")
                        }
                    }

                    OutlinedButton(
                        onClick = { showManualForm = !showManualForm },
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("IP", color = TextPrimary)
                    }
                }
            }

            // Manual IP form
            if (showManualForm) {
                item {
                    DarkCard(containerColor = SurfaceElevated) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Add TV Manually", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(
                                value = manualIp,
                                onValueChange = { manualIp = it },
                                label = { Text("TV IP Address or Hostname") },
                                placeholder = { Text("192.168.1.50") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = AccentCrimson,
                                    unfocusedBorderColor = BorderSubtle,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )
                            OutlinedTextField(
                                value = manualName,
                                onValueChange = { manualName = it },
                                label = { Text("Friendly Name (optional)") },
                                placeholder = { Text("Living Room OLED") },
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
                                onClick = {
                                    onAddManualTv(manualIp, manualName.takeIf { it.isNotBlank() })
                                    manualIp = ""
                                    manualName = ""
                                    showManualForm = false
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AccentCrimson)
                            ) {
                                Text("Add & Connect")
                            }
                        }
                    }
                }
            }

            // Saved/paired TVs
            if (pairedTvs.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    SectionHeader(title = "Paired TVs", subtitle = "Tap a saved TV to reconnect")
                }
                items(pairedTvs, key = { "paired_${it.id}" }) { tv ->
                    val isActiveConnected = connectionState is ConnectionState.Connected &&
                        connectionState.tvId == tv.id
                    DarkCard(
                        onClick = { onConnectSavedTv(tv) },
                        borderColor = if (isActiveConnected) StatusConnected.copy(alpha = 0.6f) else BorderSubtle
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(if (isActiveConnected) StatusConnectedSoft else AccentCrimsonSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tv,
                                    contentDescription = null,
                                    tint = if (isActiveConnected) StatusConnected else AccentCrimson
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tv.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = buildString {
                                        append(tv.host)
                                        append(" • ${tv.resolvedScheme.uppercase()}:${tv.resolvedPort}")
                                        tv.modelName?.let { append(" • $it") }
                                    },
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            if (isActiveConnected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Connected",
                                    tint = StatusConnected
                                )
                            }
                        }
                    }
                }
            }

            // Discovered TVs
            item {
                Spacer(modifier = Modifier.height(6.dp))
                SectionHeader(
                    title = "Discovered on Network",
                    subtitle = if (isScanning) "Listening for SSDP & mDNS responses…" else "${discoveredDevices.size} device(s) found"
                )
            }

            if (discoveredDevices.isEmpty() && !isScanning) {
                item {
                    DarkCard(containerColor = SurfaceCard) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tv,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "No LG webOS TVs found yet",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Ensure your TV is powered on, connected to the same Wi-Fi network, and LG Connect Apps is enabled. You can also add the TV's IP manually.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            items(discoveredDevices, key = { "disc_${it.host}" }) { device ->
                DarkCard(onClick = { onSelectDiscoveredTv(device) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(SurfaceElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Tv, contentDescription = null, tint = TextPrimary)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(device.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = buildString {
                                    append(device.host)
                                    device.modelName?.let { append(" • $it") }
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SmallBadge(text = device.source.label)
                                if (device.isWebOsConfirmed) {
                                    SmallBadge(text = "webOS", highlight = true)
                                }
                            }
                        }
                        Text(
                            text = "Pair",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = AccentCrimson
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallBadge(text: String, highlight: Boolean = false) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (highlight) StatusConnectedSoft else SurfaceElevated
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (highlight) StatusConnected else TextSecondary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
