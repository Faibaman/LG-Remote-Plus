package com.lgremoteplus.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lgremoteplus.data.ConnectionState
import com.lgremoteplus.ui.theme.AccentCrimson
import com.lgremoteplus.ui.theme.BorderSubtle
import com.lgremoteplus.ui.theme.StatusConnected
import com.lgremoteplus.ui.theme.StatusConnectedSoft
import com.lgremoteplus.ui.theme.StatusError
import com.lgremoteplus.ui.theme.StatusErrorSoft
import com.lgremoteplus.ui.theme.StatusPending
import com.lgremoteplus.ui.theme.StatusPendingSoft
import com.lgremoteplus.ui.theme.SurfaceCard
import com.lgremoteplus.ui.theme.SurfaceControl
import com.lgremoteplus.ui.theme.SurfaceElevated
import com.lgremoteplus.ui.theme.TextMuted
import com.lgremoteplus.ui.theme.TextPrimary
import com.lgremoteplus.ui.theme.TextSecondary

@Composable
fun ConnectionStatusPill(
    connectionState: ConnectionState,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val (label, dotColor, bgColor) = when (connectionState) {
        is ConnectionState.Connected -> Triple(
            if (connectionState.pointerReady) "Connected" else "Connected (no D-pad)",
            StatusConnected,
            StatusConnectedSoft
        )
        is ConnectionState.Connecting -> Triple("Connecting…", StatusPending, StatusPendingSoft)
        is ConnectionState.Reconnecting -> Triple(
            "Reconnecting ${connectionState.attempt}/${connectionState.maxAttempts}",
            StatusPending,
            StatusPendingSoft
        )
        is ConnectionState.Error -> Triple("Error", StatusError, StatusErrorSoft)
        ConnectionState.Disconnected -> Triple("Disconnected", TextMuted, SurfaceElevated)
    }
    val animatedBg by animateColorAsState(targetValue = bgColor, label = "pill_bg")
    val animatedDot by animateColorAsState(targetValue = dotColor, label = "pill_dot")

    Surface(
        modifier = modifier
            .clip(CircleShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = CircleShape,
        color = animatedBg,
        border = BorderStroke(1.dp, animatedDot.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(animatedDot)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (connectionState is ConnectionState.Disconnected) TextSecondary else animatedDot,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DarkCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = SurfaceCard,
    borderColor: Color = BorderSubtle,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick)
                else Modifier
            ),
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        content = content
    )
}

@Composable
fun RemoteCircleButton(
    icon: ImageVector,
    contentDescription: String,
    hapticsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 58.dp,
    containerColor: Color = SurfaceControl,
    contentColor: Color = TextPrimary,
    borderColor: Color = BorderSubtle,
    enabled: Boolean = true
) {
    val haptics = LocalHapticFeedback.current
    Surface(
        modifier = modifier
            .size(size)
            .semantics { this.contentDescription = contentDescription }
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button) {
                if (hapticsEnabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            },
        shape = CircleShape,
        color = if (enabled) containerColor else SurfaceCard,
        border = BorderStroke(1.dp, if (enabled) borderColor else BorderSubtle.copy(alpha = 0.4f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) contentColor else TextMuted,
                modifier = Modifier.size(size * 0.42f)
            )
        }
    }
}

@Composable
fun RemotePillButton(
    label: String,
    icon: ImageVector? = null,
    hapticsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = SurfaceControl,
    contentColor: Color = TextPrimary,
    enabled: Boolean = true
) {
    val haptics = LocalHapticFeedback.current
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, role = Role.Button) {
                if (hapticsEnabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            },
        shape = RoundedCornerShape(16.dp),
        color = if (enabled) containerColor else SurfaceCard,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) contentColor else TextMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) contentColor else TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun FeedbackBanner(
    message: String?,
    isError: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        val bg = if (isError) StatusErrorSoft else SurfaceElevated
        val border = if (isError) StatusError.copy(alpha = 0.5f) else AccentCrimson.copy(alpha = 0.4f)
        val icon = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.Info
        val tint = if (isError) StatusError else StatusConnected

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = bg,
            border = BorderStroke(1.dp, border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = message.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss message",
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, subtitle: String? = null) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = TextMuted
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
