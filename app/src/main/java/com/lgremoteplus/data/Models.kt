package com.lgremoteplus.data

import kotlinx.serialization.Serializable

enum class ProtocolMode(val label: String, val port: Int, val scheme: String) {
    AUTO("Auto (WSS 3001 → WS 3000)", 3001, "wss"),
    WSS("Secure WebSocket (WSS 3001)", 3001, "wss"),
    WS("Plain WebSocket (WS 3000)", 3000, "ws")
}

enum class DiscoverySource(val label: String) {
    SSDP("SSDP"),
    MDNS("mDNS"),
    MANUAL("Manual IP"),
    SAVED("Saved")
}

@Serializable
data class TvDevice(
    val id: String,
    val name: String,
    val host: String,
    val port: Int = 3001,
    val modelName: String? = null,
    val manufacturer: String? = null,
    val macAddress: String? = null,
    val source: DiscoverySource = DiscoverySource.SSDP,
    val isWebOsConfirmed: Boolean = false,
    val lastSeenEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class PairedTv(
    val id: String,
    val name: String,
    val host: String,
    val preferredProtocol: ProtocolMode = ProtocolMode.AUTO,
    val resolvedPort: Int = 3001,
    val resolvedScheme: String = "wss",
    val modelName: String? = null,
    val softwareVersion: String? = null,
    val macAddress: String? = null,
    val lastConnectedEpochMs: Long? = null,
    val hasStoredKey: Boolean = false,
    val certFingerprintSha256: String? = null
)

sealed interface ConnectionState {
    data object Disconnected : ConnectionState
    data class Connecting(val host: String, val scheme: String, val port: Int) : ConnectionState
    data class Connected(val tvId: String, val host: String, val scheme: String, val port: Int, val pointerReady: Boolean) : ConnectionState
    data class Reconnecting(val attempt: Int, val maxAttempts: Int, val host: String) : ConnectionState
    data class Error(val message: String, val recoverable: Boolean = true) : ConnectionState
}

sealed interface PairingState {
    data object Idle : PairingState
    data class Connecting(val deviceName: String, val endpoint: String) : PairingState
    data class AwaitingTvApproval(val deviceName: String, val endpoint: String) : PairingState
    data class Paired(val tv: PairedTv) : PairingState
    data class Rejected(val deviceName: String, val reason: String) : PairingState
    data class Expired(val deviceName: String, val reason: String) : PairingState
    data class Failed(val deviceName: String, val message: String) : PairingState
}

@Serializable
data class TvApp(
    val id: String,
    val title: String,
    val launchPointId: String? = null,
    val vendor: String? = null,
    val type: String? = null,
    val isSystemApp: Boolean = false,
    val isVisible: Boolean = true,
    val isAvailable: Boolean = true
)

sealed class AppLaunchResult {
    data class Success(val app: TvApp) : AppLaunchResult()
    data class Unavailable(val app: TvApp, val reason: String) : AppLaunchResult()
    data class LaunchFailed(val app: TvApp, val code: String?, val reason: String) : AppLaunchResult()
}

@Serializable
data class TvInput(
    val id: String,
    val label: String,
    val appId: String? = null,
    val connected: Boolean = false,
    val port: Int? = null
)

data class VolumeState(
    val volume: Int = 0,
    val maxVolume: Int = 100,
    val muted: Boolean = false,
    val known: Boolean = false
)

enum class DiagnosticLevel { INFO, WARN, ERROR }

data class DiagnosticsEvent(
    val timestampMs: Long = System.currentTimeMillis(),
    val level: DiagnosticLevel,
    val tag: String,
    val message: String
)

data class PortProbeResult(
    val host: String,
    val port: Int,
    val reachable: Boolean,
    val latencyMs: Long?,
    val detail: String
)

@Serializable
data class AppSettings(
    val hapticsEnabled: Boolean = true,
    val defaultProtocol: ProtocolMode = ProtocolMode.AUTO,
    val discoveryTimeoutMs: Int = 4000,
    val autoReconnect: Boolean = true,
    val diagnosticsLoggingEnabled: Boolean = true,
    val hasCompletedOnboarding: Boolean = false
)
