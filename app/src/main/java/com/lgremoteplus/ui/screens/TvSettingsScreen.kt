package com.lgremoteplus.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lgremoteplus.data.AppSettings
import com.lgremoteplus.data.ConnectionState
import com.lgremoteplus.data.PairedTv
import com.lgremoteplus.data.ProtocolMode
import com.lgremoteplus.ui.components.DarkCard
import com.lgremoteplus.ui.components.FeedbackBanner
import com.lgremoteplus.ui.components.SectionHeader
import com.lgremoteplus.ui.theme.AccentCrimson
import com.lgremoteplus.ui.theme.AccentCrimsonSoft
import com.lgremoteplus.ui.theme.AmoledBlack
import com.lgremoteplus.ui.theme.BorderSubtle
import com.lgremoteplus.ui.theme.StatusError
import com.lgremoteplus.ui.theme.SurfaceCard
import com.lgremoteplus.ui.theme.SurfaceControl
import com.lgremoteplus.ui.theme.TextMuted
import com.lgremoteplus.ui.theme.TextPrimary
import com.lgremoteplus.ui.theme.TextSecondary

@Composable
fun TvSettingsScreen(
    activeTv: PairedTv?,
    connectionState: ConnectionState,
    settings: AppSettings,
    bannerMessage: String?,
    isErrorBanner: Boolean,
    onDismissBanner: () -> Unit,
    onUpdateName: (String, String) -> Unit,
    onUpdateMac: (String, String) -> Unit,
    onUpdateProtocol: (String, ProtocolMode) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onDisconnect: () -> Unit,
    onReconnect: () -> Unit,
    onRemoveTv: (String) -> Unit,
    onOpenAbout: () -> Unit,
    onBack: () -> Unit
) {
    var nameInput by remember(activeTv?.id, activeTv?.name) { mutableStateOf(activeTv?.name.orEmpty()) }
    var macInput by remember(activeTv?.id, activeTv?.macAddress) { mutableStateOf(activeTv?.macAddress.orEmpty()) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Text("TV Settings", style = MaterialTheme.typography.headlineMedium)
            }
            IconButton(onClick = onOpenAbout) {
                Icon(Icons.Rounded.Info, contentDescription = "About and diagnostics", tint = TextSecondary)
            }
        }

        FeedbackBanner(
            message = bannerMessage,
            isError = isErrorBanner,
            onDismiss = onDismissBanner
        )

        if (activeTv != null) {
            SectionHeader(title = "Connected TV")

            DarkCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InfoRow("Host", activeTv.host)
                    InfoRow("Resolved Endpoint", "${activeTv.resolvedScheme.uppercase()}://${activeTv.host}:${activeTv.resolvedPort}")
                    activeTv.modelName?.let { InfoRow("Model", it) }
                    activeTv.softwareVersion?.let { InfoRow("Firmware", it) }
                    InfoRow("Pairing Key", if (activeTv.hasStoredKey) "Stored (Android Keystore AES-GCM)" else "Not stored")
                    activeTv.certFingerprintSha256?.let {
                        InfoRow("Pinned TLS SHA-256", it.take(23) + "…")
                    }
                }
            }

            DarkCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Display Name", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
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
                        onClick = { onUpdateName(activeTv.id, nameInput) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SurfaceControl)
                    ) {
                        Text("Save Name")
                    }
                }
            }

            DarkCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Wake-on-LAN (Power On)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Enter your TV's Wi-Fi/Ethernet MAC address to send Wake-on-LAN packets. Requires \"Turn On via Wi-Fi\" / \"Mobile TV On\" enabled in LG TV settings.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = macInput,
                        onValueChange = { macInput = it },
                        label = { Text("MAC Address") },
                        placeholder = { Text("AA:BB:CC:DD:EE:FF") },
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
                        onClick = { onUpdateMac(activeTv.id, macInput) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentCrimson)
                    ) {
                        Text("Save MAC Address")
                    }
                }
            }

            DarkCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = AccentCrimson)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Preferred Protocol", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProtocolMode.entries.forEach { mode ->
                            val label = when (mode) {
                                ProtocolMode.AUTO -> "Auto"
                                ProtocolMode.WSS -> "WSS 3001"
                                ProtocolMode.WS -> "WS 3000"
                            }
                            FilterChip(
                                selected = activeTv.preferredProtocol == mode,
                                onClick = { onUpdateProtocol(activeTv.id, mode) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AccentCrimsonSoft,
                                    selectedLabelColor = AccentCrimson,
                                    containerColor = SurfaceControl,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (connectionState is ConnectionState.Connected) {
                    OutlinedButton(
                        onClick = onDisconnect,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Icon(Icons.Rounded.LinkOff, contentDescription = null, tint = TextPrimary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Disconnect", color = TextPrimary)
                    }
                } else {
                    Button(
                        onClick = onReconnect,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentCrimson)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reconnect")
                    }
                }
                OutlinedButton(
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, StatusError.copy(alpha = 0.6f))
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = StatusError)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Unpair TV", color = StatusError)
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        SectionHeader(title = "App Preferences")

        DarkCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingToggleRow(
                    title = "Haptic Feedback",
                    subtitle = "Vibrate subtly when pressing remote controls",
                    checked = settings.hapticsEnabled,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(hapticsEnabled = enabled) } }
                )
                SettingToggleRow(
                    title = "Auto-Reconnect",
                    subtitle = "Retry dropped TV connections automatically",
                    checked = settings.autoReconnect,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(autoReconnect = enabled) } }
                )
                SettingToggleRow(
                    title = "Diagnostics Logging",
                    subtitle = "Record sanitized protocol events locally for debugging",
                    checked = settings.diagnosticsLoggingEnabled,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(diagnosticsLoggingEnabled = enabled) } }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }

    if (showDeleteDialog && activeTv != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = SurfaceCard,
            title = { Text("Remove ${activeTv.name}?", color = TextPrimary) },
            text = {
                Text(
                    "This deletes the encrypted pairing key and pinned TLS fingerprint from your phone. You will need to accept the prompt on your TV again to reconnect.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onRemoveTv(activeTv.id)
                    }
                ) {
                    Text("Remove", color = StatusError)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
        Spacer(modifier = Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = TextPrimary,
                checkedTrackColor = AccentCrimson
            )
        )
    }
}
