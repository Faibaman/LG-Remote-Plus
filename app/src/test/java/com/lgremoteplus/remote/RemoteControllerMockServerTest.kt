package com.lgremoteplus.remote

import com.lgremoteplus.applications.AppLauncherService
import com.lgremoteplus.data.AppLaunchResult
import com.lgremoteplus.data.TvApp
import com.lgremoteplus.network.PointerInputSocket
import com.lgremoteplus.network.SsapWebSocketClient
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class RemoteControllerMockServerTest {

    private lateinit var server: MockWebServer
    private lateinit var wsClient: SsapWebSocketClient
    private lateinit var pointerSocket: PointerInputSocket
    private lateinit var controller: RemoteController
    private lateinit var appService: AppLauncherService

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        wsClient = SsapWebSocketClient()
        pointerSocket = PointerInputSocket()
        controller = RemoteController(wsClient, pointerSocket)
        appService = AppLauncherService(wsClient)
    }

    @After
    fun tearDown() {
        pointerSocket.close()
        wsClient.disconnect()
        server.shutdown()
    }

    @Test
    fun parseVolumeAndInputsPayloads_extractsExpectedFields() {
        val volJson = Json.parseToJsonElement(
            """{"volumeStatus":{"volume":24,"maxVolume":100,"muteStatus":true}}"""
        ).jsonObject
        val vol = RemoteController.parseVolumePayload(volJson)
        assertEquals(24, vol.volume)
        assertTrue(vol.muted)
        assertTrue(vol.known)

        val inputsJson = Json.parseToJsonElement(
            """{"devices":[{"id":"HDMI_1","label":"HDMI 1","connected":true,"port":1},{"id":"HDMI_2","label":"HDMI 2","connected":false,"port":2}]}"""
        ).jsonObject
        val inputs = RemoteController.parseInputsPayload(inputsJson)
        assertEquals(2, inputs.size)
        assertEquals("HDMI_1", inputs[0].id)
        assertTrue(inputs[0].connected)
    }

    @Test
    fun sendCommandsAndLaunchApp_againstMockSsapWebSocketServer() = runBlocking {
        server.enqueue(
            MockResponse().withWebSocketUpgrade(object : WebSocketListener() {
                override fun onMessage(webSocket: WebSocket, text: String) {
                    val obj = Json.parseToJsonElement(text).jsonObject
                    val id = obj["id"].toString().trim('"')
                    val uri = obj["uri"].toString().trim('"')
                    when (uri) {
                        RemoteCommands.URI_VOLUME_UP ->
                            webSocket.send("""{"type":"response","id":"$id","payload":{"returnValue":true}}""")
                        RemoteCommands.URI_GET_VOLUME ->
                            webSocket.send("""{"type":"response","id":"$id","payload":{"volume":18,"maxVolume":100,"muted":false}}""")
                        RemoteCommands.URI_LAUNCH_APP ->
                            webSocket.send("""{"type":"response","id":"$id","payload":{"returnValue":false,"errorCode":"404","errorText":"App not installed"}}""")
                    }
                }

                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    webSocket.close(code, reason)
                }
            })
        )

        wsClient.connect(host = server.hostName, scheme = "ws", port = server.port)
        val opened = withTimeout(5000) {
            wsClient.isOpen.first { it }
        }
        assertTrue("Expected mock WebSocket to open", opened)

        val volUp = controller.volumeUp()
        assertTrue(volUp.isSuccess)

        val volState = controller.getVolume()
        assertTrue(volState.isSuccess)
        assertEquals(18, volState.getOrThrow().volume)

        val missingAppResult = appService.launchApp(TvApp(id = "missing.app", title = "Missing"))
        assertTrue(missingAppResult is AppLaunchResult.Unavailable)
    }
}
