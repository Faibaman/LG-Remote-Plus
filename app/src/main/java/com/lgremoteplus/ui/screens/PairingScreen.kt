package com.lgremoteplus.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.lgremoteplus.data.PairingState
import com.lgremoteplus.data.ProtocolMode
import com.lgremoteplus.data.TvDevice
import com.lgremoteplus.ui.components.DarkCard
import com.lgremoteplus.ui.theme.AccentCrimson
import com.lgremoteplus.ui.theme.AccentCrimsonSoft
import com.lgremoteplus.ui.theme.AmoledBlack
import com.lgremoteplus.ui.theme.BorderSubtle
import com.lgremoteplus.ui.theme.StatusConnected
import com.lgremoteplus.ui.theme.StatusConnectedSoft
import com.lgremoteplus.ui.theme.StatusError
import com.lgremoteplus.ui.theme.StatusErrorSoft
import com.lgremoteplus.ui.theme.StatusPending
import com.lgremoteplus.ui.theme.StatusPendingSoft
import com.lgremoteplus.ui.theme.SurfaceControl
import com.lgremoteplus.ui.theme.TextPrimary
import com.lgremoteplus.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun PairingScreen(
    device: TvDevice?,
    defaultProtocol: ProtocolMode,
    pairingState: PairingState,
    onStartPairing: (TvDevice, ProtocolMode, Boolean) -> Unit,
    onCancel: () -> Unit,
    onPairedSuccess: () -> Unit
) {
    var selectedMode by remember(defaultProtocol) { mutableStateOf(defaultProtocol) }

    LaunchedEffect(pairingState) {
        if (pairingState is PairingState.Paired) {
            delay(850)
            onPairedSuccess()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onCancel) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text("Pair TV", style = MaterialTheme.typography.headlineMedium)
        }

        if (device == null) {
            DarkCard {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("No TV selected", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Go back to Discovery and choose an LG webOS TV to pair.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            return@Column
        }

        // Device summary card
        DarkCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(AccentCrimsonSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Tv, contentDescription = null, tint = AccentCrimson, modifier = Modifier.size(28.dp))
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(device.name, style = MaterialTheme.typography.titleLarge)
                    Text(device.host, style = MaterialTheme.typography.bodyMedium)
                    device.modelName?.let {
                        Text(it, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Protocol selector
        DarkCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = AccentCrimson, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Connection Protocol", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    "Auto tries encrypted WSS (3001) with certificate fingerprint pinning first, then falls back to WS (3000) for older webOS TVs.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProtocolMode.entries.forEach { mode ->
                        val shortLabel = when (mode) {
                            ProtocolMode.AUTO -> "Auto"
                            ProtocolMode.WSS -> "WSS 3001"
                            ProtocolMode.WS -> "WS 3000"
                        }
                        FilterChip(
                            selected = selectedMode == mode,
                            onClick = { selectedMode = mode },
                            label = { Text(shortLabel) },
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

        // Live pairing state card
        when (pairingState) {
            PairingState.Idle -> {
                DarkCard {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Ready to Pair", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "1. Keep your LG TV turned on.\n" +
                                "2. Tap \"Request Pairing\" below.\n" +
                                "3. Press \"Accept\" on the prompt shown on your TV screen.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            is PairingState.Connecting -> {
                DarkCard(containerColor = StatusPendingSoft, borderColor = StatusPending.copy(alpha = 0.4f)) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(color = StatusPending, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text("Connecting to TV…", style = MaterialTheme.typography.titleMedium, color = StatusPending)
                            Text(pairingState.endpoint, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            is PairingState.AwaitingTvApproval -> {
                DarkCard(containerColor = StatusPendingSoft, borderColor = StatusPending.copy(alpha = 0.5f)) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(color = StatusPending, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                "Check your TV screen",
                                style = MaterialTheme.typography.titleLarge,
                                color = StatusPending
                            )
                        }
                        Text(
                            "Use your physical LG remote to select \"Accept\" on the pairing prompt for LG Remote+.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                }
            }

            is PairingState.Paired -> {
                DarkCard(containerColor = StatusConnectedSoft, borderColor = StatusConnected.copy(alpha = 0.5f)) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = "Paired",
                            tint = StatusConnected,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Paired Securely!", style = MaterialTheme.typography.titleLarge, color = StatusConnected)
                            Text(
                                "Pairing key encrypted with Android Keystore. Opening remote…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            is PairingState.Rejected -> {
                ErrorPairingCard(
                    title = "Pairing Declined",
                    detail = pairingState.reason,
                    isWarning = false
                )
            }

            is PairingState.Expired -> {
                ErrorPairingCard(
                    title = "Pairing Key Expired",
                    detail = pairingState.reason,
                    isWarning = true
                )
            }

            is PairingState.Failed -> {
                ErrorPairingCard(
                    title = "Connection Failed",
                    detail = pairingState.message,
                    isWarning = false
                )
            }
        }

        // Actions
        Spacer(modifier = Modifier.height(6.dp))
        when (pairingState) {
            is PairingState.Connecting, is PairingState.AwaitingTvApproval -> {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Text("Cancel Pairing", color = TextPrimary)
                }
            }

            is PairingState.Paired -> {
                Button(
                    onClick = onPairedSuccess,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusConnected)
                ) {
                    Text("Open Remote", color = AmoledBlack, fontWeight = FontWeight.SemiBold)
                }
            }

            else -> {
                val forceRePair = pairingState is PairingState.Expired || pairingState is PairingState.Rejected
                Button(
                    onClick = { onStartPairing(device, selectedMode, forceRePair) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentCrimson)
                ) {
                    Text(
                        text = if (forceRePair) "Re-pair TV" else "Request Pairing",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun ErrorPairingCard(title: String, detail: String, isWarning: Boolean) {
    val accent = if (isWarning) StatusPending else StatusError
    val bg = if (isWarning) StatusPendingSoft else StatusErrorSoft
    DarkCard(containerColor = bg, borderColor = accent.copy(alpha = 0.5f)) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isWarning) Icons.Rounded.WarningAmber else Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = accent
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = accent)
            }
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
        }
    }
}
