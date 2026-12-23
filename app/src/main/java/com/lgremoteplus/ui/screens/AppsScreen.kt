package com.lgremoteplus.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lgremoteplus.data.ConnectionState
import com.lgremoteplus.data.TvApp
import com.lgremoteplus.ui.components.ConnectionStatusPill
import com.lgremoteplus.ui.components.DarkCard
import com.lgremoteplus.ui.components.FeedbackBanner
import com.lgremoteplus.ui.theme.AccentCrimson
import com.lgremoteplus.ui.theme.AccentCrimsonSoft
import com.lgremoteplus.ui.theme.AmoledBlack
import com.lgremoteplus.ui.theme.BorderSubtle
import com.lgremoteplus.ui.theme.StatusPending
import com.lgremoteplus.ui.theme.StatusPendingSoft
import com.lgremoteplus.ui.theme.SurfaceElevated
import com.lgremoteplus.ui.theme.TextMuted
import com.lgremoteplus.ui.theme.TextPrimary
import com.lgremoteplus.ui.theme.TextSecondary

@Composable
fun AppsScreen(
    connectionState: ConnectionState,
    apps: List<TvApp>,
    isLoading: Boolean,
    errorMessage: String?,
    bannerMessage: String?,
    isErrorBanner: Boolean,
    onDismissBanner: () -> Unit,
    onRefresh: () -> Unit,
    onLaunchApp: (TvApp) -> Unit
) {
    val isConnected = connectionState is ConnectionState.Connected
    var query by remember { mutableStateOf("") }

    LaunchedEffect(isConnected) {
        if (isConnected && apps.isEmpty() && !isLoading) {
            onRefresh()
        }
    }

    val filtered = remember(apps, query) {
        if (query.isBlank()) apps
        else apps.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.id.contains(query, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .safeDrawingPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("TV Apps", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = if (isConnected) "${apps.size} app(s) reported by TV" else "Connect to a TV to list apps",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                ConnectionStatusPill(connectionState = connectionState)
                IconButton(onClick = onRefresh, enabled = isConnected && !isLoading) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh TV apps", tint = TextPrimary)
                }
            }
        }

        FeedbackBanner(
            message = bannerMessage,
            isError = isErrorBanner,
            onDismiss = onDismissBanner,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search installed apps…") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextMuted) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AccentCrimson,
                unfocusedBorderColor = BorderSubtle,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            )
        )

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = AccentCrimson)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Loading TV applications…", style = MaterialTheme.typography.bodyMedium)
                }
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!errorMessage.isNullOrBlank()) {
                item {
                    DarkCard(containerColor = StatusPendingSoft, borderColor = StatusPending.copy(alpha = 0.5f)) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StatusPending)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(errorMessage, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    DarkCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.Apps, contentDescription = null, tint = TextMuted, modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (!isConnected) "TV not connected" else "No matching apps found",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (!isConnected) {
                                    "Connect to your LG webOS TV to load its installed launch points."
                                } else {
                                    "Try another search term or tap refresh."
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            items(filtered, key = { it.id }) { app ->
                DarkCard(
                    onClick = if (isConnected) { { onLaunchApp(app) } } else null,
                    borderColor = if (app.isAvailable) BorderSubtle else StatusPending.copy(alpha = 0.35f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (app.isAvailable) AccentCrimsonSoft else SurfaceElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = app.title.take(1).uppercase(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (app.isAvailable) AccentCrimson else TextMuted
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (app.isAvailable) TextPrimary else TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = app.id,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!app.isAvailable) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Surface(shape = RoundedCornerShape(6.dp), color = StatusPendingSoft) {
                                    Text(
                                        text = "Unavailable on TV",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StatusPending,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        if (app.isAvailable) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Launch ${app.title}",
                                tint = if (isConnected) AccentCrimson else TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}
