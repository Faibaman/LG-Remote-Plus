package com.lgremoteplus.data

import com.lgremoteplus.applications.AppLauncherService
import com.lgremoteplus.discovery.DiscoveryService
import com.lgremoteplus.network.PointerInputSocket
import com.lgremoteplus.network.SocketEvent
import com.lgremoteplus.network.SsapIncomingMessage
import com.lgremoteplus.network.SsapProtocol
import com.lgremoteplus.network.SsapWebSocketClient
import com.lgremoteplus.pairing.PairingManifest
import com.lgremoteplus.pairing.PairingStateReducer
import com.lgremoteplus.remote.RemoteCommands
import com.lgremoteplus.remote.RemoteController
import com.lgremoteplus.security.MacAddressValidator
import com.lgremoteplus.security.SecureStorage
import com.lgremoteplus.settings.SettingsManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class TvRepository(
    val preferencesStore: PreferencesStore,
    val secureStorage: SecureStorage,
    val settingsManager: SettingsManager,
    val discoveryService: DiscoveryService
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _diagnostics = MutableStateFlow<List<DiagnosticsEvent>>(emptyList())
    val diagnostics: StateFlow<List<DiagnosticsEvent>> = _diagnostics.asStateFlow()

    val wsClient = SsapWebSocketClient(onLog = { log(DiagnosticLevel.INFO, "SSAP", it) })
    val pointerSocket = PointerInputSocket(onLog = { log(DiagnosticLevel.INFO, "PTR", it) })
    val remoteController = RemoteController(wsClient, pointerSocket)
    val appLauncherService = AppLauncherService(wsClient)

    private val _pairedTvs = MutableStateFlow<List<PairedTv>>(emptyList())
    val pairedTvs: StateFlow<List<PairedTv>> = _pairedTvs.asStateFlow()

    private val _activeTvId = MutableStateFlow<String?>(null)
    val activeTvId: StateFlow<String?> = _activeTvId.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _pairingState = MutableStateFlow<PairingState>(PairingState.Idle)
    val pairingState: StateFlow<PairingState> = _pairingState.asStateFlow()

    private val _volumeState = MutableStateFlow(VolumeState())
    val volumeState: StateFlow<VolumeState> = _volumeState.asStateFlow()

    private val _isKeyboardFocused = MutableStateFlow(false)
    val isKeyboardFocused: StateFlow<Boolean> = _isKeyboardFocused.asStateFlow()

    private val _tvInputs = MutableStateFlow<List<TvInput>>(emptyList())
    val tvInputs: StateFlow<List<TvInput>> = _tvInputs.asStateFlow()

    private val _apps = MutableStateFlow<List<TvApp>>(emptyList())
    val apps: StateFlow<List<TvApp>> = _apps.asStateFlow()

    private val _appsLoading = MutableStateFlow(false)
    val appsLoading: StateFlow<Boolean> = _appsLoading.asStateFlow()

    private val _appsError = MutableStateFlow<String?>(null)
    val appsError: StateFlow<String?> = _appsError.asStateFlow()

    private var activeAttemptDevice: TvDevice? = null
    private var activeAttemptScheme: String = "wss"
    private var activeAttemptPort: Int = 3001
    private var activeAttemptProtocolMode: ProtocolMode = ProtocolMode.AUTO
    private var activeAttemptForcePairing: Boolean = false
    private var activeAttemptHadKey: Boolean = false
    private var allowFallbackToWs: Boolean = false
    private var userInitiatedDisconnect: Boolean = false
    private var reconnectJob: Job? = null
    private var reconnectAttempt: Int = 0
    private var observedPointerReady: Boolean = false

    init {
        scope.launch {
            preferencesStore.pairedTvsFlow.collectLatest { list ->
                _pairedTvs.value = list
            }
        }
        scope.launch {
            preferencesStore.activeTvIdFlow.collectLatest { id ->
                _activeTvId.value = id
            }
        }
        scope.launch {
            preferencesStore.settingsFlow.collectLatest { current ->
                _settings.value = current
            }
        }
        scope.launch {
            pointerSocket.isReady.collectLatest { ready ->
                observedPointerReady = ready
                val current = _connectionState.value
                if (current is ConnectionState.Connected) {
                    _connectionState.value = current.copy(pointerReady = ready)
                }
            }
        }
        scope.launch {
            wsClient.events.collect { event ->
                handleSocketEvent(event)
            }
        }
    }

    fun log(level: DiagnosticLevel, tag: String, message: String) {
        if (!_settings.value.diagnosticsLoggingEnabled && level == DiagnosticLevel.INFO) return
        val sanitized = SsapProtocol.sanitizeForLog(message)
        _diagnostics.update { list ->
            (listOf(DiagnosticsEvent(level = level, tag = tag, message = sanitized)) + list).take(150)
        }
    }

    fun clearDiagnostics() {
        _diagnostics.value = emptyList()
    }

    fun getActivePairedTv(): PairedTv? {
        val id = _activeTvId.value ?: return _pairedTvs.value.firstOrNull()
        return _pairedTvs.value.firstOrNull { it.id == id } ?: _pairedTvs.value.firstOrNull()
    }

    fun startPairing(
        device: TvDevice,
        protocolMode: ProtocolMode = _settings.value.defaultProtocol,
        forcePairing: Boolean = false
    ) {
        reconnectJob?.cancel()
        userInitiatedDisconnect = false
        activeAttemptDevice = device
        activeAttemptProtocolMode = protocolMode
        activeAttemptForcePairing = forcePairing
        allowFallbackToWs = protocolMode == ProtocolMode.AUTO

        val existingKey = if (forcePairing) null else secureStorage.getClientKey(device.id)
        activeAttemptHadKey = !existingKey.isNullOrBlank()

        val (scheme, port) = when (protocolMode) {
            ProtocolMode.AUTO -> "wss" to 3001
            ProtocolMode.WSS -> "wss" to 3001
            ProtocolMode.WS -> "ws" to 3000
        }
        dialEndpoint(device, scheme, port, existingKey)
    }

    fun connectToPairedTv(tv: PairedTv) {
        val device = TvDevice(
            id = tv.id,
            name = tv.name,
            host = tv.host,
            port = tv.resolvedPort,
            modelName = tv.modelName,
            macAddress = tv.macAddress,
            source = DiscoverySource.SAVED,
            isWebOsConfirmed = true
        )
        startPairing(device, tv.preferredProtocol, forcePairing = false)
    }

    private fun dialEndpoint(
        device: TvDevice,
        scheme: String,
        port: Int,
        existingKey: String?
    ) {
        activeAttemptScheme = scheme
        activeAttemptPort = port
        val pinnedFp = if (activeAttemptForcePairing) null else secureStorage.getCertFingerprint(device.id)
        val endpoint = "$scheme://${device.host}:$port"

        _pairingState.value = PairingState.Connecting(device.name, endpoint)
        _connectionState.value = ConnectionState.Connecting(device.host, scheme, port)

        pointerSocket.close()
        wsClient.connect(
            host = device.host,
            scheme = scheme,
            port = port,
            pinnedFingerprintSha256 = pinnedFp
        )

        // Wait briefly for onOpen which sends register; existingKey is read directly onOpened
        activeAttemptHadKey = !existingKey.isNullOrBlank()
    }

    private fun handleSocketEvent(event: SocketEvent) {
        val device = activeAttemptDevice ?: return
        when (event) {
            is SocketEvent.Opened -> {
                reconnectAttempt = 0
                val clientKey = if (activeAttemptForcePairing) null else secureStorage.getClientKey(device.id)
                val payload = PairingManifest.buildRegisterPayload(
                    clientKey = clientKey,
                    forcePairing = activeAttemptForcePairing
                )
                val frame = SsapProtocol.buildRegisterMessage(
                    id = wsClient.nextRequestId("register"),
                    payload = payload
                )
                wsClient.sendRaw(frame)
            }

            is SocketEvent.Message -> {
                val msg = event.message
                if (_pairingState.value !is PairingState.Paired) {
                    val observedFp = wsClient.getObservedCertFingerprint()
                    val nextPairing = PairingStateReducer.reduce(
                        current = _pairingState.value,
                        device = device,
                        scheme = activeAttemptScheme,
                        port = activeAttemptPort,
                        protocolMode = activeAttemptProtocolMode,
                        message = msg,
                        hadExistingClientKey = activeAttemptHadKey,
                        observedCertFingerprint = observedFp
                    )
                    _pairingState.value = nextPairing

                    if (msg is SsapIncomingMessage.Registered && nextPairing is PairingState.Paired) {
                        val key = msg.clientKey
                        if (!key.isNullOrBlank()) {
                            secureStorage.saveClientKey(device.id, key)
                        }
                        if (!observedFp.isNullOrBlank()) {
                            secureStorage.saveCertFingerprint(device.id, observedFp)
                        }
                        val existing = _pairedTvs.value.firstOrNull { it.id == device.id }
                        val savedTv = nextPairing.tv.copy(
                            macAddress = existing?.macAddress ?: device.macAddress,
                            softwareVersion = existing?.softwareVersion
                        )
                        scope.launch {
                            upsertPairedTv(savedTv)
                            preferencesStore.saveActiveTvId(savedTv.id)
                        }
                        _connectionState.value = ConnectionState.Connected(
                            tvId = savedTv.id,
                            host = savedTv.host,
                            scheme = activeAttemptScheme,
                            port = activeAttemptPort,
                            pointerReady = observedPointerReady
                        )
                        log(DiagnosticLevel.INFO, "PAIR", "Paired successfully with ${savedTv.name}")
                        onConnectedBootstrap(savedTv)
                    } else if (nextPairing is PairingState.Expired) {
                        // Clear invalid stored key so the next attempt starts clean
                        secureStorage.removeClientKey(device.id)
                        _connectionState.value = ConnectionState.Error(nextPairing.reason, recoverable = true)
                    } else if (nextPairing is PairingState.Rejected) {
                        _connectionState.value = ConnectionState.Error(nextPairing.reason, recoverable = true)
                    } else if (nextPairing is PairingState.Failed) {
                        _connectionState.value = ConnectionState.Error(nextPairing.message, recoverable = true)
                    }
                }
            }

            is SocketEvent.Closed -> {
                pointerSocket.close()
                if (!userInitiatedDisconnect && _pairingState.value is PairingState.Paired) {
                    _connectionState.value = ConnectionState.Disconnected
                    scheduleReconnectIfEnabled()
                } else if (_connectionState.value is ConnectionState.Connecting) {
                    _connectionState.value = ConnectionState.Disconnected
                }
            }

            is SocketEvent.Failure -> {
                pointerSocket.close()
                if (allowFallbackToWs && activeAttemptScheme == "wss" && !event.isTlsError) {
                    allowFallbackToWs = false
                    log(DiagnosticLevel.WARN, "NET", "WSS 3001 unavailable; falling back to WS 3000")
                    val existingKey = if (activeAttemptForcePairing) null else secureStorage.getClientKey(device.id)
                    dialEndpoint(device, "ws", 3000, existingKey)
                    return
                }

                if (_pairingState.value !is PairingState.Paired) {
                    _pairingState.value = PairingState.Failed(
                        deviceName = device.name,
                        message = if (event.isTlsError) {
                            "TLS certificate verification failed (${event.message}). Try re-pairing or switch protocol to WS 3000."
                        } else {
                            "Unable to reach ${device.host}:$activeAttemptPort (${event.message}). Make sure the TV is on and on the same Wi-Fi network."
                        }
                    )
                }
                _connectionState.value = ConnectionState.Error(event.message, recoverable = !event.isTlsError)

                if (!userInitiatedDisconnect && !event.isTlsError && _pairedTvs.value.any { it.id == device.id }) {
                    scheduleReconnectIfEnabled()
                }
            }
        }
    }

    private fun onConnectedBootstrap(tv: PairedTv) {
        scope.launch {
            // 1. Pointer input socket for D-pad/OK/Back/Home/Menu
            val ptrResult = wsClient.request(RemoteCommands.URI_GET_POINTER_SOCKET, timeoutMs = 4000)
            ptrResult.onSuccess { res ->
                val socketPath = res.payload["socketPath"]?.jsonPrimitive?.contentOrNull
                if (!socketPath.isNullOrBlank()) {
                    pointerSocket.connect(
                        socketPath = socketPath,
                        expectedHost = tv.host,
                        pinnedFingerprintSha256 = secureStorage.getCertFingerprint(tv.id)
                    )
                }
            }.onFailure {
                log(DiagnosticLevel.WARN, "PTR", "Could not acquire pointer socket: ${it.message}")
            }

            // 2. Subscribe to volume changes
            wsClient.subscribe(RemoteCommands.URI_GET_VOLUME) { msg ->
                if (msg is SsapIncomingMessage.Response) {
                    _volumeState.value = RemoteController.parseVolumePayload(msg.payload)
                }
            }

            // 3. Subscribe to remote keyboard focus state
            wsClient.subscribe(RemoteCommands.URI_IME_REGISTER) { msg ->
                if (msg is SsapIncomingMessage.Response) {
                    val focused = msg.payload["currentWidget"]?.let {
                        runCatching { it.jsonObject["focus"]?.jsonPrimitive?.booleanOrNull }.getOrNull()
                    }
                    if (focused != null) {
                        _isKeyboardFocused.value = focused
                    }
                }
            }

            // 4. Fetch TV metadata (model / firmware)
            val sysInfo = wsClient.request(RemoteCommands.URI_SYSTEM_INFO, timeoutMs = 3000)
            val swInfo = wsClient.request(RemoteCommands.URI_SW_INFO, timeoutMs = 3000)
            val modelName = sysInfo.getOrNull()?.payload?.get("modelName")?.jsonPrimitive?.contentOrNull
            val swVer = swInfo.getOrNull()?.payload?.let { p ->
                listOfNotNull(
                    p["major_ver"]?.jsonPrimitive?.contentOrNull,
                    p["minor_ver"]?.jsonPrimitive?.contentOrNull
                ).joinToString(".").takeIf { it.isNotBlank() }
                    ?: p["product_name"]?.jsonPrimitive?.contentOrNull
            }
            if (modelName != null || swVer != null) {
                upsertPairedTv(
                    tv.copy(
                        modelName = modelName ?: tv.modelName,
                        softwareVersion = swVer ?: tv.softwareVersion
                    )
                )
            }

            // 5. Load external inputs & installed apps in background
            refreshInputs()
            refreshApps()
        }
    }

    private fun scheduleReconnectIfEnabled() {
        if (!_settings.value.autoReconnect || userInitiatedDisconnect) return
        val tv = getActivePairedTv() ?: return
        if (reconnectJob?.isActive == true) return
        val maxAttempts = 3
        reconnectJob = scope.launch {
            while (reconnectAttempt < maxAttempts && !userInitiatedDisconnect) {
                reconnectAttempt++
                _connectionState.value = ConnectionState.Reconnecting(reconnectAttempt, maxAttempts, tv.host)
                val backoffMs = 1500L * reconnectAttempt
                log(DiagnosticLevel.INFO, "NET", "Reconnect attempt $reconnectAttempt/$maxAttempts in ${backoffMs}ms")
                delay(backoffMs)
                if (userInitiatedDisconnect) break
                connectToPairedTv(tv)
                return@launch
            }
        }
    }

    fun disconnect() {
        userInitiatedDisconnect = true
        reconnectJob?.cancel()
        pointerSocket.close()
        wsClient.disconnect()
        _connectionState.value = ConnectionState.Disconnected
        _isKeyboardFocused.value = false
        _pairingState.value = PairingState.Idle
        log(DiagnosticLevel.INFO, "NET", "Disconnected from TV")
    }

    fun resetPairingState() {
        _pairingState.value = PairingState.Idle
    }

    suspend fun removePairedTv(tvId: String) {
        if (_activeTvId.value == tvId) {
            disconnect()
        }
        secureStorage.clearAllForTv(tvId)
        val updated = _pairedTvs.value.filterNot { it.id == tvId }
        _pairedTvs.value = updated
        preferencesStore.savePairedTvs(updated)
        if (_activeTvId.value == tvId) {
            val nextId = updated.firstOrNull()?.id
            _activeTvId.value = nextId
            preferencesStore.saveActiveTvId(nextId)
        }
        log(DiagnosticLevel.INFO, "PAIR", "Removed paired TV credentials")
    }

    suspend fun selectActiveTv(tv: PairedTv) {
        _activeTvId.value = tv.id
        preferencesStore.saveActiveTvId(tv.id)
    }

    suspend fun updateTvMacAddress(tvId: String, rawMac: String): Result<Unit> {
        val normalized = if (rawMac.isBlank()) {
            null
        } else {
            MacAddressValidator.normalize(rawMac)
                ?: return Result.failure(IllegalArgumentException("Use MAC format AA:BB:CC:DD:EE:FF"))
        }
        val existing = _pairedTvs.value.firstOrNull { it.id == tvId }
            ?: return Result.failure(IllegalStateException("TV not found"))
        upsertPairedTv(existing.copy(macAddress = normalized))
        return Result.success(Unit)
    }

    suspend fun updateTvProtocol(tvId: String, mode: ProtocolMode) {
        val existing = _pairedTvs.value.firstOrNull { it.id == tvId } ?: return
        upsertPairedTv(existing.copy(preferredProtocol = mode))
    }

    suspend fun updateTvName(tvId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        val existing = _pairedTvs.value.firstOrNull { it.id == tvId } ?: return
        upsertPairedTv(existing.copy(name = trimmed))
    }

    suspend fun refreshInputs(): Result<List<TvInput>> {
        val res = remoteController.getExternalInputs()
        res.onSuccess { _tvInputs.value = it }
        return res
    }

    suspend fun refreshApps() {
        _appsLoading.value = true
        _appsError.value = null
        val res = appLauncherService.fetchApps()
        res.onSuccess {
            _apps.value = it
        }.onFailure { err ->
            _appsError.value = err.message ?: "Unable to fetch TV applications."
            log(DiagnosticLevel.WARN, "APPS", "App list failed: ${err.message}")
        }
        _appsLoading.value = false
    }

    private suspend fun upsertPairedTv(tv: PairedTv) {
        val current = _pairedTvs.value.toMutableList()
        val idx = current.indexOfFirst { it.id == tv.id }
        if (idx >= 0) current[idx] = tv else current.add(0, tv)
        _pairedTvs.value = current
        preferencesStore.savePairedTvs(current)
    }

    fun release() {
        disconnect()
    }
}
