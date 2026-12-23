package com.lgremoteplus.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lgremoteplus.R
import com.lgremoteplus.ui.theme.AccentCrimson
import com.lgremoteplus.ui.theme.BorderSubtle
import com.lgremoteplus.ui.theme.SurfaceCard
import com.lgremoteplus.ui.theme.SurfaceControl
import com.lgremoteplus.ui.theme.SurfaceElevated
import com.lgremoteplus.ui.theme.TextMuted
import com.lgremoteplus.ui.theme.TextPrimary

@Composable
fun DPadControl(
    enabled: Boolean,
    hapticsEnabled: Boolean,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit,
    onOk: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val trigger: (() -> Unit) -> Unit = { action ->
        if (hapticsEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        action()
    }

    val cdUp = stringResource(R.string.cd_nav_up)
    val cdDown = stringResource(R.string.cd_nav_down)
    val cdLeft = stringResource(R.string.cd_nav_left)
    val cdRight = stringResource(R.string.cd_nav_right)
    val cdOk = stringResource(R.string.cd_nav_ok)

    Surface(
        modifier = modifier.size(236.dp),
        shape = CircleShape,
        color = SurfaceCard,
        border = BorderStroke(1.5.dp, if (enabled) BorderSubtle else BorderSubtle.copy(alpha = 0.4f))
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.background(
                Brush.radialGradient(
                    colors = listOf(SurfaceElevated.copy(alpha = 0.85f), SurfaceCard)
                )
            )
        ) {
            // Up
            Box(
                modifier = Modifier
                    .offset(y = (-78).dp)
                    .size(64.dp)
                    .semantics { contentDescription = cdUp }
                    .clip(CircleShape)
                    .clickable(enabled = enabled, role = Role.Button) { trigger(onUp) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = cdUp,
                    tint = if (enabled) TextPrimary else TextMuted,
                    modifier = Modifier.size(34.dp)
                )
            }

            // Down
            Box(
                modifier = Modifier
                    .offset(y = 78.dp)
                    .size(64.dp)
                    .semantics { contentDescription = cdDown }
                    .clip(CircleShape)
                    .clickable(enabled = enabled, role = Role.Button) { trigger(onDown) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = cdDown,
                    tint = if (enabled) TextPrimary else TextMuted,
                    modifier = Modifier.size(34.dp)
                )
            }

            // Left
            Box(
                modifier = Modifier
                    .offset(x = (-78).dp)
                    .size(64.dp)
                    .semantics { contentDescription = cdLeft }
                    .clip(CircleShape)
                    .clickable(enabled = enabled, role = Role.Button) { trigger(onLeft) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = cdLeft,
                    tint = if (enabled) TextPrimary else TextMuted,
                    modifier = Modifier.size(34.dp)
                )
            }

            // Right
            Box(
                modifier = Modifier
                    .offset(x = 78.dp)
                    .size(64.dp)
                    .semantics { contentDescription = cdRight }
                    .clip(CircleShape)
                    .clickable(enabled = enabled, role = Role.Button) { trigger(onRight) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = cdRight,
                    tint = if (enabled) TextPrimary else TextMuted,
                    modifier = Modifier.size(34.dp)
                )
            }

            // Center OK button
            Surface(
                modifier = Modifier
                    .size(86.dp)
                    .semantics { contentDescription = cdOk }
                    .clip(CircleShape)
                    .clickable(enabled = enabled, role = Role.Button) {
                        if (hapticsEnabled) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        onOk()
                    },
                shape = CircleShape,
                color = if (enabled) SurfaceControl else SurfaceElevated,
                border = BorderStroke(
                    width = 2.dp,
                    color = if (enabled) AccentCrimson.copy(alpha = 0.7f) else BorderSubtle
                )
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "OK",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (enabled) TextPrimary else TextMuted
                    )
                }
            }
        }
    }
}
