package com.lgremoteplus.network

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.TimeUnit

/**
 * Connects to the secondary webOS Pointer Input Socket returned by
 * `ssap://com.webos.service.networkinput/getPointerInputSocket`.
 *
 * Navigation buttons (UP, DOWN, LEFT, RIGHT, ENTER, BACK, HOME, MENU, EXIT)
 * require this socket on LG webOS TVs.
 */
class PointerInputSocket(
    private val onLog: (String) -> Unit = {}
) {
    private var webSocket: WebSocket? = null
    private var client: OkHttpClient? = null

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    fun connect(
        socketPath: String,
        expectedHost: String,
        pinnedFingerprintSha256: String?
    ) {
        close()
        val isWss = socketPath.startsWith("wss://", ignoreCase = true)
        val builder = OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .pingInterval(20, TimeUnit.SECONDS)

        if (isWss) {
            val tls = TvTlsConfig.createTofuBundle(expectedHost, pinnedFingerprintSha256)
            builder.sslSocketFactory(tls.sslSocketFactory, tls.trustManager)
            builder.hostnameVerifier(tls.hostnameVerifier)
        }

        val okClient = builder.build()
        client = okClient
        val request = Request.Builder().url(socketPath).build()
        onLog("Opening pointer socket: ${SsapProtocol.sanitizeForLog(socketPath)}")

        webSocket = okClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                _isReady.value = true
                onLog("Pointer input socket connected")
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                _isReady.value = false
                webSocket.close(code, reason)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                _isReady.value = false
                onLog("Pointer input socket closed ($code)")
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                _isReady.value = false
                onLog("Pointer input socket error: ${t.message}")
            }
        })
    }

    fun sendButton(buttonName: String): Boolean {
        val ws = webSocket ?: return false
        if (!_isReady.value) return false
        val frame = SsapProtocol.buildPointerButtonFrame(buttonName)
        return ws.send(frame)
    }

    fun close() {
        _isReady.value = false
        runCatching { webSocket?.close(1000, "Closing") }
        webSocket = null
        runCatching { client?.dispatcher?.executorService?.shutdown() }
        client = null
    }
}
