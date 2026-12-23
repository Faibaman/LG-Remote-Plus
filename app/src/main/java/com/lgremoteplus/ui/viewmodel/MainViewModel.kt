package com.lgremoteplus.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lgremoteplus.data.AppLaunchResult
import com.lgremoteplus.data.AppSettings
import com.lgremoteplus.data.ConnectionState
import com.lgremoteplus.data.DiagnosticLevel
import com.lgremoteplus.data.DiagnosticsEvent
import com.lgremoteplus.data.PairedTv
import com.lgremoteplus.data.PairingState
import com.lgremoteplus.data.PortProbeResult
import com.lgremoteplus.data.ProtocolMode
import com.lgremoteplus.data.TvApp
import com.lgremoteplus.data.TvDevice
import com.lgremoteplus.data.TvInput
import com.lgremoteplus.data.TvRepository
import com.lgremoteplus.data.VolumeState
import com.lgremoteplus.network.NetworkDiagnostics
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainViewModel(
    private val appContext: Context,
    private val repository: TvRepository
) : ViewModel() {

    val discoveredDevices: StateFlow<List<TvDevice>> = repository.discoveryService.discoveredDevices
    val isScanning: StateFlow<Boolean> = repository.discoveryService.isScanning
    val pairedTvs: StateFlow<List<PairedTv>> = repository.pairedTvs
    val activeTvId: StateFlow<String?> = repository.activeTvId
    val settings: StateFlow<AppSettings> = repository.settings
    val connectionState: StateFlow<ConnectionState> = repository.connectionState
    val pairingState: StateFlow<PairingState> = repository.pairingState
    val volumeState: StateFlow<VolumeState> = repository.volumeState
    val isKeyboardFocused: StateFlow<Boolean> = repository.isKeyboardFocused
    val tvInputs: StateFlow<List<TvInput>> = repository.tvInputs
    val apps: StateFlow<List<TvApp>> = repository.apps
    val appsLoading: StateFlow<Boolean> = repository.appsLoading
    val appsError: StateFlow<String?> = repository.appsError
    val diagnostics: StateFlow<List<DiagnosticsEvent>> = repository.diagnostics

    private val _selectedDeviceForPairing = MutableStateFlow<TvDevice?>(null)
    val selectedDeviceForPairing: StateFlow<TvDevice?> = _selectedDeviceForPairing.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isErrorBanner = MutableStateFlow(false)
    val isErrorBanner: StateFlow<Boolean> = _isErrorBanner.asStateFlow()

    private val _appLaunchFeedback = MutableStateFlow<AppLaunchResult?>(null)
    val appLaunchFeedback: StateFlow<AppLaunchResult?> = _appLaunchFeedback.asStateFlow()

    private val _probeResults = MutableStateFlow<List<PortProbeResult>>(emptyList())
    val probeResults: StateFlow<List<PortProbeResult>> = _probeResults.asStateFlow()

    private val _isProbing = MutableStateFlow(false)
    val isProbing: StateFlow<Boolean> = _isProbing.asStateFlow()

    val isWifiConnected: Boolean
        get() = NetworkDiagnostics.isOnWifiOrEthernet(appContext)

    val localIpAddress: String?
        get() = NetworkDiagnostics.getLocalIpv4Address()

    fun activePairedTv(): PairedTv? = repository.getActivePairedTv()

    fun clearBanner() {
        _statusBanner.value = null
        _isErrorBanner.value = false
    }

    private fun showFeedback(message: String, isError: Boolean = false) {
        _statusBanner.value = message
        _isErrorBanner.value = isError
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            repository.settingsManager.setOnboardingCompleted(settings.value)
        }
    }

    fun startDiscovery() {
        viewModelScope.launch {
            if (!NetworkDiagnostics.isOnWifiOrEthernet(appContext)) {
                showFeedback("Connect to the same Wi-Fi network as your LG TV to scan.", isError = true)
                return@launch
            }
            repository.discoveryService.discover(timeoutMs = settings.value.discoveryTimeoutMs)
        }
    }

    fun addManualTv(host: String, name: String?, onSuccess: (TvDevice) -> Unit) {
        viewModelScope.launch {
            val result = repository.discoveryService.createManualDevice(host, name)
            result.onSuccess { device ->
                showFeedback("Added ${device.name}")
                onSuccess(device)
            }.onFailure { err ->
                showFeedback(err.message ?: "Invalid IP or hostname", isError = true)
            }
        }
    }

    fun selectDeviceForPairing(device: TvDevice) {
        _selectedDeviceForPairing.value = device
        repository.resetPairingState()
    }

    fun beginPairing(device: TvDevice, protocolMode: ProtocolMode, forcePairing: Boolean = false) {
        _selectedDeviceForPairing.value = device
        repository.startPairing(device, protocolMode, forcePairing)
    }

    fun connectToSavedTv(tv: PairedTv) {
        _selectedDeviceForPairing.value = TvDevice(
            id = tv.id,
            name = tv.name,
            host = tv.host,
            port = tv.resolvedPort,
            modelName = tv.modelName,
            macAddress = tv.macAddress,
            isWebOsConfirmed = true
        )
        repository.connectToPairedTv(tv)
    }

    fun disconnectTv() {
        repository.disconnect()
        showFeedback("Disconnected from TV")
    }

    fun removePairedTv(tvId: String) {
        viewModelScope.launch {
            repository.removePairedTv(tvId)
            showFeedback("Paired TV removed and credentials cleared.")
        }
    }

    fun selectActiveTv(tv: PairedTv) {
        viewModelScope.launch {
            repository.selectActiveTv(tv)
        }
    }

    fun updateTvMacAddress(tvId: String, mac: String) {
        viewModelScope.launch {
            val res = repository.updateTvMacAddress(tvId, mac)
            res.onSuccess {
                showFeedback("MAC address saved for Wake-on-LAN.")
            }.onFailure {
                showFeedback(it.message ?: "Invalid MAC address", isError = true)
            }
        }
    }

    fun updateTvName(tvId: String, name: String) {
        viewModelScope.launch {
            repository.updateTvName(tvId, name)
            showFeedback("TV name updated.")
        }
    }

    fun updateTvProtocol(tvId: String, mode: ProtocolMode) {
        viewModelScope.launch {
            repository.updateTvProtocol(tvId, mode)
            showFeedback("Preferred protocol set to ${mode.label}.")
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            repository.settingsManager.update(transform, settings.value)
        }
    }

    // Remote controls
    fun volumeUp() = runRemoteCommand("Volume up") { repository.remoteController.volumeUp() }
    fun volumeDown() = runRemoteCommand("Volume down") { repository.remoteController.volumeDown() }
    fun toggleMute() {
        val nextMute = !volumeState.value.muted
        runRemoteCommand(if (nextMute) "Muted" else "Unmuted") {
            repository.remoteController.setMute(nextMute)
        }
    }

    fun powerOff() = runRemoteCommand("Power-off command sent") {
        repository.remoteController.powerOff()
    }

    fun wakeTv() {
        val tv = activePairedTv()
        val mac = tv?.macAddress
        if (mac.isNullOrBlank()) {
            showFeedback("Add your TV's MAC address in Connected TV Settings to use Wake-on-LAN.", isError = true)
            return
        }
        viewModelScope.launch {
            val result = repository.remoteController.wakeOnLan(mac, tv.host)
            result.onSuccess {
                showFeedback("Wake-on-LAN packet sent to $mac (requires 'Turn On via Wi-Fi' on TV).")
                repository.log(DiagnosticLevel.INFO, "WOL", "Magic packet sent to $mac")
            }.onFailure {
                showFeedback("Wake-on-LAN failed: ${it.message}", isError = true)
                repository.log(DiagnosticLevel.ERROR, "WOL", "Magic packet error: ${it.message}")
            }
        }
    }

    fun navButton(buttonName: String) {
        val result = repository.remoteController.sendNavigationButton(buttonName)
        result.onFailure {
            showFeedback(it.message ?: "Navigation socket unavailable", isError = true)
        }
    }

    fun mediaPlay() = runRemoteCommand(null) { repository.remoteController.play() }
    fun mediaPause() = runRemoteCommand(null) { repository.remoteController.pause() }
    fun mediaRewind() = runRemoteCommand(null) { repository.remoteController.rewind() }
    fun mediaFastForward() = runRemoteCommand(null) { repository.remoteController.fastForward() }

    fun refreshInputs() {
        viewModelScope.launch {
            repository.refreshInputs().onFailure {
                showFeedback("Could not load TV inputs: ${it.message}", isError = true)
            }
        }
    }

    fun switchInput(input: TvInput) = runRemoteCommand("Switched to ${input.label}") {
        repository.remoteController.switchInput(input.id)
    }

    // Keyboard / IME
    fun sendText(text: String, replace: Boolean = false) {
        if (text.isEmpty() && !replace) return
        runRemoteCommand("Sent text to TV") {
            repository.remoteController.insertText(text, replace)
        }
    }

    fun sendBackspace(count: Int = 1) = runRemoteCommand(null) {
        repository.remoteController.deleteCharacters(count)
    }

    fun sendEnterKey() = runRemoteCommand("Enter sent") {
        repository.remoteController.sendEnterKey()
    }

    // Apps
    fun refreshApps() {
        viewModelScope.launch {
            repository.refreshApps()
        }
    }

    fun launchApp(app: TvApp) {
        viewModelScope.launch {
            val result = repository.appLauncherService.launchApp(app)
            _appLaunchFeedback.value = result
            when (result) {
                is AppLaunchResult.Success -> showFeedback("Launched ${app.title}")
                is AppLaunchResult.Unavailable -> showFeedback(result.reason, isError = true)
                is AppLaunchResult.LaunchFailed -> showFeedback("Failed to launch ${app.title}: ${result.reason}", isError = true)
            }
        }
    }

    fun clearAppLaunchFeedback() {
        _appLaunchFeedback.value = null
    }

    // Diagnostics
    fun runPortProbe(host: String) {
        val target = host.trim()
        if (target.isEmpty()) return
        viewModelScope.launch {
            _isProbing.value = true
            val p3001 = NetworkDiagnostics.probePort(target, 3001, timeoutMs = 1800)
            val p3000 = NetworkDiagnostics.probePort(target, 3000, timeoutMs = 1800)
            val p1900 = NetworkDiagnostics.probePort(target, 1900, timeoutMs = 1000)
            _probeResults.value = listOf(p3001, p3000, p1900)
            repository.log(DiagnosticLevel.INFO, "DIAG", "Probed $target: 3001=${p3001.reachable}, 3000=${p3000.reachable}")
            _isProbing.value = false
        }
    }

    fun clearDiagnostics() {
        repository.clearDiagnostics()
    }

    private fun runRemoteCommand(successMsg: String?, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            val result = block()
            result.onSuccess {
                if (successMsg != null) showFeedback(successMsg)
            }.onFailure { err ->
                showFeedback(err.message ?: "Command failed", isError = true)
                repository.log(DiagnosticLevel.WARN, "CMD", err.message ?: "Command failed")
            }
        }
    }
}
