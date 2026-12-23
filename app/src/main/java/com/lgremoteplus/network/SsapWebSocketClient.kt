package com.lgremoteplus.network

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonObject
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

sealed interface SocketEvent {
    data class Opened(val observedCertFingerprint: String?) : SocketEvent
    data class Message(val message: SsapIncomingMessage) : SocketEvent
    data class Closed(val code: Int, val reason: String) : SocketEvent
    data class Failure(val message: String, val isTlsError: Boolean) : SocketEvent
}

class SsapWebSocketClient(
    private val onLog: (String) -> Unit = {}
) {
    private val idCounter = AtomicInteger(1)
    private val pendingRequests = ConcurrentHashMap<String, CompletableDeferred<SsapIncomingMessage>>()
    private val subscriptionHandlers = ConcurrentHashMap<String, (SsapIncomingMessage) -> Unit>()

    private var okHttpClient: OkHttpClient? = null
    private var webSocket: WebSocket? = null
    private var tlsBundle: TvTlsBundle? = null

    private val _events = MutableSharedFlow<SocketEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<SocketEvent> = _events.asSharedFlow()

    private val _isOpen = MutableStateFlow(false)
    val isOpen: StateFlow<Boolean> = _isOpen.asStateFlow()

    fun connect(
        host: String,
        scheme: String,
        port: Int,
        pinnedFingerprintSha256: String? = null,
        connectTimeoutSeconds: Long = 6
    ) {
        disconnect()
        val url = "$scheme://$host:$port"
        val builder = OkHttpClient.Builder()
            .connectTimeout(connectTimeoutSeconds, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .writeTimeout(5, TimeUnit.SECONDS)
            .pingInterval(20, TimeUnit.SECONDS)

        if (scheme.equals("wss", ignoreCase = true)) {
            val bundle = TvTlsConfig.createTofuBundle(host, pinnedFingerprintSha256)
            tlsBundle = bundle
            builder.sslSocketFactory(bundle.sslSocketFactory, bundle.trustManager)
            builder.hostnameVerifier(bundle.hostnameVerifier)
        } else {
            tlsBundle = null
        }

        val client = builder.build()
        okHttpClient = client
        val request = Request.Builder().url(url).build()
        onLog("Connecting to $url")

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                _isOpen.value = true
                val fp = tlsBundle?.lastObservedFingerprint?.invoke()
                onLog("WebSocket opened ($url)")
                _events.tryEmit(SocketEvent.Opened(fp))
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                onLog("← ${SsapProtocol.sanitizeForLog(text.take(240))}")
                val parsed = SsapProtocol.parseIncoming(text)
                val id = parsed.id
                if (id != null) {
                    pendingRequests.remove(id)?.complete(parsed)
                    subscriptionHandlers[id]?.invoke(parsed)
                }
                _events.tryEmit(SocketEvent.Message(parsed))
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                _isOpen.value = false
                webSocket.close(code, reason)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                _isOpen.value = false
                cancelPending("Socket closed ($code: $reason)")
                onLog("WebSocket closed ($code)")
                _events.tryEmit(SocketEvent.Closed(code, reason))
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                _isOpen.value = false
                val msg = t.message ?: t::class.java.simpleName
                val isTls = t is javax.net.ssl.SSLException ||
                    msg.contains("fingerprint", ignoreCase = true) ||
                    msg.contains("certificate", ignoreCase = true)
                cancelPending("Connection error: $msg")
                onLog("WebSocket failure: $msg")
                _events.tryEmit(SocketEvent.Failure(msg, isTls))
            }
        })
    }

    fun sendRaw(frame: String): Boolean {
        val ws = webSocket ?: return false
        onLog("→ ${SsapProtocol.sanitizeForLog(frame.take(240))}")
        return ws.send(frame)
    }

    fun nextRequestId(prefix: String = "req"): String = "${prefix}_${idCounter.getAndIncrement()}"

    suspend fun request(
        uri: String,
        payload: JsonObject? = null,
        timeoutMs: Long = 5000
    ): Result<SsapIncomingMessage.Response> {
        val ws = webSocket
        if (ws == null || !_isOpen.value) {
            return Result.failure(IllegalStateException("Not connected to TV."))
        }
        val id = nextRequestId("cmd")
        val deferred = CompletableDeferred<SsapIncomingMessage>()
        pendingRequests[id] = deferred

        val frame = SsapProtocol.buildRequestMessage(id = id, uri = uri, payload = payload)
        onLog("→ ${SsapProtocol.sanitizeForLog(frame)}")
        if (!ws.send(frame)) {
            pendingRequests.remove(id)
            return Result.failure(IllegalStateException("Failed to send SSAP command."))
        }

        return try {
            val response = withTimeout(timeoutMs) { deferred.await() }
            when (response) {
                is SsapIncomingMessage.Response -> Result.success(response)
                is SsapIncomingMessage.Error -> Result.failure(SsapException(response.error))
                else -> Result.failure(IllegalStateException("Unexpected response for $uri"))
            }
        } catch (e: Exception) {
            pendingRequests.remove(id)
            Result.failure(e)
        }
    }

    fun subscribe(
        uri: String,
        payload: JsonObject? = null,
        onEvent: (SsapIncomingMessage) -> Unit
    ): String? {
        val ws = webSocket ?: return null
        if (!_isOpen.value) return null
        val id = nextRequestId("sub")
        subscriptionHandlers[id] = onEvent
        val frame = SsapProtocol.buildSubscribeMessage(id = id, uri = uri, payload = payload)
        onLog("→ ${SsapProtocol.sanitizeForLog(frame)}")
        if (!ws.send(frame)) {
            subscriptionHandlers.remove(id)
            return null
        }
        return id
    }

    fun clearSubscriptions() {
        subscriptionHandlers.clear()
    }

    fun getObservedCertFingerprint(): String? = tlsBundle?.lastObservedFingerprint?.invoke()

    private fun cancelPending(reason: String) {
        val ex = IllegalStateException(reason)
        pendingRequests.values.forEach { it.completeExceptionally(ex) }
        pendingRequests.clear()
        subscriptionHandlers.clear()
    }

    fun disconnect() {
        _isOpen.value = false
        cancelPending("Disconnected")
        runCatching { webSocket?.close(1000, "User disconnected") }
        webSocket = null
        runCatching { okHttpClient?.dispatcher?.executorService?.shutdown() }
        okHttpClient = null
    }
}

class SsapException(override val message: String) : Exception(message)
