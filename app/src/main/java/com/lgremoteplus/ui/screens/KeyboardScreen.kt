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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.lgremoteplus.data.ConnectionState
import com.lgremoteplus.remote.RemoteCommands
import com.lgremoteplus.ui.components.ConnectionStatusPill
import com.lgremoteplus.ui.components.DarkCard
import com.lgremoteplus.ui.components.FeedbackBanner
import com.lgremoteplus.ui.components.RemotePillButton
import com.lgremoteplus.ui.theme.AccentCrimson
import com.lgremoteplus.ui.theme.AmoledBlack
import com.lgremoteplus.ui.theme.BorderSubtle
import com.lgremoteplus.ui.theme.StatusConnected
import com.lgremoteplus.ui.theme.StatusConnectedSoft
import com.lgremoteplus.ui.theme.StatusPending
import com.lgremoteplus.ui.theme.SurfaceCard
import com.lgremoteplus.ui.theme.TextMuted
import com.lgremoteplus.ui.theme.TextPrimary
import com.lgremoteplus.ui.theme.TextSecondary

@Composable
fun KeyboardScreen(
    connectionState: ConnectionState,
    isKeyboardFocused: Boolean,
    hapticsEnabled: Boolean,
    bannerMessage: String?,
    isErrorBanner: Boolean,
    onDismissBanner: () -> Unit,
    onSendText: (String, Boolean) -> Unit,
    onBackspace: (Int) -> Unit,
    onEnter: () -> Unit,
    onNavButton: (String) -> Unit,
    onBack: () -> Unit
) {
    val isConnected = connectionState is ConnectionState.Connected
    var text by remember { mutableStateOf("") }
    var replaceMode by remember { mutableStateOf(false) }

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
                Text("TV Keyboard", style = MaterialTheme.typography.headlineMedium)
            }
            ConnectionStatusPill(connectionState = connectionState)
        }

        FeedbackBanner(
            message = bannerMessage,
            isError = isErrorBanner,
            onDismiss = onDismissBanner
        )

        DarkCard(
            containerColor = if (isKeyboardFocused) StatusConnectedSoft else SurfaceCard,
            borderColor = if (isKeyboardFocused) StatusConnected.copy(alpha = 0.5f) else BorderSubtle
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Keyboard,
                    contentDescription = null,
                    tint = if (isKeyboardFocused) StatusConnected else StatusPending,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = if (isKeyboardFocused) "TV text field is active" else "Select a text field on your TV",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isKeyboardFocused) StatusConnected else TextPrimary
                    )
                    Text(
                        text = "Uses webOS IME commands (insertText, deleteCharacters, sendEnterKey). Some third-party apps use custom keyboards that may ignore remote input.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text("Text to send to TV") },
            placeholder = { Text("Search movies, type URLs, passwords…") },
            enabled = isConnected,
            minLines = 3,
            maxLines = 5,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(
                onSend = {
                    if (text.isNotEmpty() && isConnected) {
                        onSendText(text, replaceMode)
                        text = ""
                    }
                }
            ),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AccentCrimson,
                unfocusedBorderColor = BorderSubtle,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            )
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Replace existing text", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Off = append to current TV input field",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
            }
            Switch(
                checked = replaceMode,
                onCheckedChange = { replaceMode = it },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = TextPrimary,
                    checkedTrackColor = AccentCrimson
                )
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    onSendText(text, replaceMode)
                    text = ""
                },
                enabled = isConnected && text.isNotEmpty(),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentCrimson)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Send Text")
            }

            OutlinedButton(
                onClick = { text = "" },
                enabled = text.isNotEmpty(),
                modifier = Modifier.height(50.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Text("Clear", color = TextSecondary)
            }
        }

        DarkCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Special Keys", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RemotePillButton(
                        label = "Backspace",
                        icon = Icons.AutoMirrored.Rounded.Backspace,
                        hapticsEnabled = hapticsEnabled,
                        onClick = { onBackspace(1) },
                        enabled = isConnected,
                        modifier = Modifier.weight(1f)
                    )
                    RemotePillButton(
                        label = "Enter",
                        icon = Icons.AutoMirrored.Rounded.KeyboardReturn,
                        hapticsEnabled = hapticsEnabled,
                        onClick = onEnter,
                        enabled = isConnected,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RemotePillButton(
                        label = "Del ×5",
                        hapticsEnabled = hapticsEnabled,
                        onClick = { onBackspace(5) },
                        enabled = isConnected,
                        modifier = Modifier.weight(1f)
                    )
                    RemotePillButton(
                        label = "Back",
                        hapticsEnabled = hapticsEnabled,
                        onClick = { onNavButton(RemoteCommands.BTN_BACK) },
                        enabled = isConnected,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
