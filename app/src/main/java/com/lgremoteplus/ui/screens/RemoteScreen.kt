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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Input
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lgremoteplus.R
import com.lgremoteplus.data.ConnectionState
import com.lgremoteplus.data.PairedTv
import com.lgremoteplus.data.TvInput
import com.lgremoteplus.data.VolumeState
import com.lgremoteplus.remote.RemoteCommands
import com.lgremoteplus.ui.components.ConnectionStatusPill
import com.lgremoteplus.ui.components.DPadControl
import com.lgremoteplus.ui.components.DarkCard
import com.lgremoteplus.ui.components.FeedbackBanner
import com.lgremoteplus.ui.components.RemoteCircleButton
import com.lgremoteplus.ui.components.RemotePillButton
import com.lgremoteplus.ui.theme.AccentCrimson
import com.lgremoteplus.ui.theme.AccentCrimsonSoft
import com.lgremoteplus.ui.theme.AmoledBlack
import com.lgremoteplus.ui.theme.BorderSubtle
import com.lgremoteplus.ui.theme.StatusConnected
import com.lgremoteplus.ui.theme.StatusConnectedSoft
import com.lgremoteplus.ui.theme.SurfaceCard
import com.lgremoteplus.ui.theme.SurfaceControl
import com.lgremoteplus.ui.theme.SurfaceElevated
import com.lgremoteplus.ui.theme.TextMuted
import com.lgremoteplus.ui.theme.TextPrimary
import com.lgremoteplus.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemoteScreen(
    activeTv: PairedTv?,
    connectionState: ConnectionState,
    volumeState: VolumeState,
    tvInputs: List<TvInput>,
    hapticsEnabled: Boolean,
    bannerMessage: String?,
    isErrorBanner: Boolean,
    onDismissBanner: () -> Unit,
    onPowerOff: () -> Unit,
    onWakeTv: () -> Unit,
    onVolumeUp: () -> Unit,
    onVolumeDown: () -> Unit,
    onToggleMute: () -> Unit,
    onNavButton: (String) -> Unit,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onRewind: () -> Unit,
    onFastForward: () -> Unit,
    onRefreshInputs: () -> Unit,
    onSwitchInput: (TvInput) -> Unit,
    onReconnect: () -> Unit,
    onOpenKeyboard: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDiscovery: () -> Unit
) {
    val isConnected = connectionState is ConnectionState.Connected
    var showInputSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activeTv?.name ?: "No TV Paired",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                ConnectionStatusPill(
                    connectionState = connectionState,
                    onClick = { if (activeTv != null && !isConnected) onReconnect() else onOpenDiscovery() }
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onOpenKeyboard) {
                    Icon(Icons.Rounded.Keyboard, contentDescription = "Open keyboard", tint = TextPrimary)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Connected TV settings", tint = TextSecondary)
                }
            }
        }

        FeedbackBanner(
            message = bannerMessage,
            isError = isErrorBanner,
            onDismiss = onDismissBanner
        )

        if (activeTv == null) {
            DarkCard(onClick = onOpenDiscovery) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("No TV paired yet", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Tap here to discover and pair your LG webOS TV.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        // Power / Wake / Inputs row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RemoteCircleButton(
                icon = Icons.Rounded.PowerSettingsNew,
                contentDescription = stringResource(R.string.cd_power_off),
                hapticsEnabled = hapticsEnabled,
                onClick = onPowerOff,
                size = 60.dp,
                containerColor = AccentCrimsonSoft,
                contentColor = AccentCrimson,
                borderColor = AccentCrimson.copy(alpha = 0.55f),
                enabled = isConnected
            )

            RemotePillButton(
                label = "Wake TV",
                icon = Icons.Rounded.WbSunny,
                hapticsEnabled = hapticsEnabled,
                onClick = onWakeTv,
                containerColor = SurfaceElevated,
                enabled = activeTv != null
            )

            RemoteCircleButton(
                icon = Icons.AutoMirrored.Rounded.Input,
                contentDescription = "Select TV input",
                hapticsEnabled = hapticsEnabled,
                onClick = {
                    onRefreshInputs()
                    showInputSheet = true
                },
                size = 60.dp,
                enabled = isConnected
            )
        }

        // D-Pad + Navigation
        Spacer(modifier = Modifier.height(2.dp))
        DPadControl(
            enabled = isConnected,
            hapticsEnabled = hapticsEnabled,
            onUp = { onNavButton(RemoteCommands.BTN_UP) },
            onDown = { onNavButton(RemoteCommands.BTN_DOWN) },
            onLeft = { onNavButton(RemoteCommands.BTN_LEFT) },
            onRight = { onNavButton(RemoteCommands.BTN_RIGHT) },
            onOk = { onNavButton(RemoteCommands.BTN_ENTER) }
        )

        // Back / Home / Menu row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            RemotePillButton(
                label = "Back",
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                hapticsEnabled = hapticsEnabled,
                onClick = { onNavButton(RemoteCommands.BTN_BACK) },
                enabled = isConnected,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(10.dp))
            RemotePillButton(
                label = "Home",
                icon = Icons.Rounded.Home,
                hapticsEnabled = hapticsEnabled,
                onClick = { onNavButton(RemoteCommands.BTN_HOME) },
                enabled = isConnected,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(10.dp))
            RemotePillButton(
                label = "Menu",
                icon = Icons.Rounded.Menu,
                hapticsEnabled = hapticsEnabled,
                onClick = { onNavButton(RemoteCommands.BTN_MENU) },
                enabled = isConnected,
                modifier = Modifier.weight(1f)
            )
        }

        // Volume card
        DarkCard(containerColor = SurfaceCard) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                RemoteCircleButton(
                    icon = Icons.AutoMirrored.Rounded.VolumeDown,
                    contentDescription = stringResource(R.string.cd_volume_down),
                    hapticsEnabled = hapticsEnabled,
                    onClick = onVolumeDown,
                    size = 54.dp,
                    enabled = isConnected
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (volumeState.known) {
                            if (volumeState.muted) "MUTED" else "${volumeState.volume}"
                        } else "VOL",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (volumeState.muted) AccentCrimson else TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    RemotePillButton(
                        label = if (volumeState.muted) "Unmute" else "Mute",
                        icon = Icons.AutoMirrored.Rounded.VolumeOff,
                        hapticsEnabled = hapticsEnabled,
                        onClick = onToggleMute,
                        containerColor = if (volumeState.muted) AccentCrimsonSoft else SurfaceControl,
                        contentColor = if (volumeState.muted) AccentCrimson else TextPrimary,
                        enabled = isConnected
                    )
                }
                RemoteCircleButton(
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = stringResource(R.string.cd_volume_up),
                    hapticsEnabled = hapticsEnabled,
                    onClick = onVolumeUp,
                    size = 54.dp,
                    enabled = isConnected
                )
            }
        }

        // Media playback controls
        DarkCard(containerColor = SurfaceCard) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RemoteCircleButton(
                    icon = Icons.Rounded.FastRewind,
                    contentDescription = "Rewind",
                    hapticsEnabled = hapticsEnabled,
                    onClick = onRewind,
                    size = 52.dp,
                    enabled = isConnected
                )
                RemoteCircleButton(
                    icon = Icons.Rounded.PlayArrow,
                    contentDescription = "Play",
                    hapticsEnabled = hapticsEnabled,
                    onClick = onPlay,
                    size = 56.dp,
                    containerColor = SurfaceElevated,
                    enabled = isConnected
                )
                RemoteCircleButton(
                    icon = Icons.Rounded.Pause,
                    contentDescription = "Pause",
                    hapticsEnabled = hapticsEnabled,
                    onClick = onPause,
                    size = 56.dp,
                    containerColor = SurfaceElevated,
                    enabled = isConnected
                )
                RemoteCircleButton(
                    icon = Icons.Rounded.FastForward,
                    contentDescription = "Fast forward",
                    hapticsEnabled = hapticsEnabled,
                    onClick = onFastForward,
                    size = 52.dp,
                    enabled = isConnected
                )
            }
        }

        if (!isConnected && activeTv != null) {
            RemotePillButton(
                label = "Reconnect to ${activeTv.name}",
                icon = Icons.Rounded.Refresh,
                hapticsEnabled = hapticsEnabled,
                onClick = onReconnect,
                containerColor = AccentCrimsonSoft,
                contentColor = AccentCrimson,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
    }

    if (showInputSheet) {
        ModalBottomSheet(
            onDismissRequest = { showInputSheet = false },
            sheetState = rememberModalBottomSheetState(),
            containerColor = SurfaceCard
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("TV Inputs", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onRefreshInputs) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh inputs", tint = TextSecondary)
                    }
                }
                if (tvInputs.isEmpty()) {
                    Text(
                        "No external inputs reported by the TV yet. Tap refresh while connected.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                } else {
                    tvInputs.forEach { input ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = SurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (input.connected) StatusConnected.copy(alpha = 0.4f) else BorderSubtle
                            ),
                            onClick = {
                                onSwitchInput(input)
                                showInputSheet = false
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(input.label, style = MaterialTheme.typography.titleMedium)
                                    Text(input.id, style = MaterialTheme.typography.labelSmall)
                                }
                                if (input.connected) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = StatusConnectedSoft) {
                                        Text(
                                            "Active",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StatusConnected,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
