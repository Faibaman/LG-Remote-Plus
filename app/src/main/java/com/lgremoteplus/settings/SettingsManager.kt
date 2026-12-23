package com.lgremoteplus.settings

import com.lgremoteplus.data.AppSettings
import com.lgremoteplus.data.PreferencesStore
import com.lgremoteplus.data.ProtocolMode
import kotlinx.coroutines.flow.Flow

class SettingsManager(private val preferencesStore: PreferencesStore) {
    val settingsFlow: Flow<AppSettings> = preferencesStore.settingsFlow

    suspend fun update(transform: (AppSettings) -> AppSettings, current: AppSettings): AppSettings {
        val updated = transform(current)
        preferencesStore.saveSettings(updated)
        return updated
    }

    suspend fun setOnboardingCompleted(current: AppSettings): AppSettings =
        update({ it.copy(hasCompletedOnboarding = true) }, current)

    suspend fun setHapticsEnabled(current: AppSettings, enabled: Boolean): AppSettings =
        update({ it.copy(hapticsEnabled = enabled) }, current)

    suspend fun setDefaultProtocol(current: AppSettings, mode: ProtocolMode): AppSettings =
        update({ it.copy(defaultProtocol = mode) }, current)

    suspend fun setDiscoveryTimeoutMs(current: AppSettings, timeoutMs: Int): AppSettings =
        update({ it.copy(discoveryTimeoutMs = timeoutMs.coerceIn(2000, 12000)) }, current)

    suspend fun setAutoReconnect(current: AppSettings, enabled: Boolean): AppSettings =
        update({ it.copy(autoReconnect = enabled) }, current)

    suspend fun setDiagnosticsLoggingEnabled(current: AppSettings, enabled: Boolean): AppSettings =
        update({ it.copy(diagnosticsLoggingEnabled = enabled) }, current)
}
