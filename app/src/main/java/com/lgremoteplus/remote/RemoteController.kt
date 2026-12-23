package com.lgremoteplus.remote

import com.lgremoteplus.data.TvInput
import com.lgremoteplus.data.VolumeState
import com.lgremoteplus.network.PointerInputSocket
import com.lgremoteplus.network.SsapWebSocketClient
import com.lgremoteplus.network.WakeOnLanSender
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class RemoteController(
    private val wsClient: SsapWebSocketClient,
    private val pointerSocket: PointerInputSocket
) {
    suspend fun volumeUp(): Result<Unit> =
        wsClient.request(RemoteCommands.URI_VOLUME_UP).map { }

    suspend fun volumeDown(): Result<Unit> =
        wsClient.request(RemoteCommands.URI_VOLUME_DOWN).map { }

    suspend fun setMute(muted: Boolean): Result<Unit> =
        wsClient.request(
            RemoteCommands.URI_SET_MUTE,
            buildJsonObject { put("mute", muted) }
        ).map { }

    suspend fun getVolume(): Result<VolumeState> =
        wsClient.request(RemoteCommands.URI_GET_VOLUME).map { response ->
            parseVolumePayload(response.payload)
        }

    suspend fun powerOff(): Result<Unit> =
        wsClient.request(RemoteCommands.URI_TURN_OFF).map { }

    suspend fun wakeOnLan(macAddress: String, hostIpHint: String?): Result<Unit> =
        WakeOnLanSender.send(macAddress = macAddress, hostIpHint = hostIpHint)

    suspend fun play(): Result<Unit> =
        wsClient.request(RemoteCommands.URI_MEDIA_PLAY).map { }

    suspend fun pause(): Result<Unit> =
        wsClient.request(RemoteCommands.URI_MEDIA_PAUSE).map { }

    suspend fun rewind(): Result<Unit> =
        wsClient.request(RemoteCommands.URI_MEDIA_REWIND).map { }

    suspend fun fastForward(): Result<Unit> =
        wsClient.request(RemoteCommands.URI_MEDIA_FAST_FORWARD).map { }

    suspend fun getExternalInputs(): Result<List<TvInput>> =
        wsClient.request(RemoteCommands.URI_GET_INPUT_LIST).map { response ->
            parseInputsPayload(response.payload)
        }

    suspend fun switchInput(inputId: String): Result<Unit> =
        wsClient.request(
            RemoteCommands.URI_SWITCH_INPUT,
            buildJsonObject { put("inputId", inputId) }
        ).map { }

    fun sendNavigationButton(buttonName: String): Result<Unit> {
        return if (pointerSocket.sendButton(buttonName)) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("Pointer input socket is not ready. Reconnect or try again in a moment."))
        }
    }

    suspend fun insertText(text: String, replace: Boolean = false): Result<Unit> =
        wsClient.request(
            RemoteCommands.URI_IME_INSERT_TEXT,
            buildJsonObject {
                put("text", text)
                put("replace", if (replace) 1 else 0)
            }
        ).map { }

    suspend fun deleteCharacters(count: Int = 1): Result<Unit> =
        wsClient.request(
            RemoteCommands.URI_IME_DELETE_CHARS,
            buildJsonObject { put("count", count.coerceAtLeast(1)) }
        ).map { }

    suspend fun sendEnterKey(): Result<Unit> =
        wsClient.request(RemoteCommands.URI_IME_SEND_ENTER).map { }

    companion object {
        fun parseVolumePayload(payload: JsonObject): VolumeState {
            val status = (payload["volumeStatus"] as? JsonObject) ?: payload
            val vol = status["volume"]?.jsonPrimitive?.intOrNull ?: 0
            val max = status["maxVolume"]?.jsonPrimitive?.intOrNull ?: 100
            val muted = status["muteStatus"]?.jsonPrimitive?.booleanOrNull
                ?: status["muted"]?.jsonPrimitive?.booleanOrNull
                ?: false
            val hasData = status.containsKey("volume") || status.containsKey("muted") || status.containsKey("muteStatus")
            return VolumeState(volume = vol, maxVolume = max, muted = muted, known = hasData)
        }

        fun parseInputsPayload(payload: JsonObject): List<TvInput> {
            val devices = payload["devices"] as? JsonArray ?: return emptyList()
            return devices.mapNotNull { element ->
                val obj = runCatching { element.jsonObject }.getOrNull() ?: return@mapNotNull null
                val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val label = obj["label"]?.jsonPrimitive?.contentOrNull ?: id
                TvInput(
                    id = id,
                    label = label,
                    appId = obj["appId"]?.jsonPrimitive?.contentOrNull,
                    connected = obj["connected"]?.jsonPrimitive?.booleanOrNull ?: false,
                    port = obj["port"]?.jsonPrimitive?.intOrNull
                )
            }
        }
    }
}
