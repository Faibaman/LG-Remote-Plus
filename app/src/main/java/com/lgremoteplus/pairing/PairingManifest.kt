package com.lgremoteplus.pairing

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

object PairingManifest {
    /**
     * Standard LG webOS SSAP permissions required for LG Remote+ features.
     * Note: We intentionally avoid requesting unused permissions.
     */
    val PERMISSIONS = listOf(
        "LAUNCH",
        "LAUNCH_WEBAPP",
        "APP_TO_APP",
        "CLOSE",
        "TEST_OPEN",
        "TEST_PROTECTED",
        "CONTROL_AUDIO",
        "CONTROL_DISPLAY",
        "CONTROL_INPUT_JOYSTICK",
        "CONTROL_INPUT_MEDIA_RECORDING",
        "CONTROL_INPUT_MEDIA_PLAYBACK",
        "CONTROL_INPUT_TV",
        "CONTROL_POWER",
        "CONTROL_MOUSE_AND_KEYBOARD",
        "READ_APP_STATUS",
        "READ_CURRENT_CHANNEL",
        "READ_INPUT_DEVICE_LIST",
        "READ_NETWORK_STATE",
        "READ_RUNNING_APPS",
        "READ_TV_CHANNEL_LIST",
        "READ_INSTALLED_APPS",
        "WRITE_NOTIFICATION_TOAST"
    )

    fun buildRegisterPayload(clientKey: String? = null, forcePairing: Boolean = false): JsonObject {
        return buildJsonObject {
            put("forcePairing", forcePairing)
            put("pairingType", "PROMPT")
            if (!clientKey.isNullOrBlank()) {
                put("client-key", clientKey)
            }
            put(
                "manifest",
                buildJsonObject {
                    put("manifestVersion", 1)
                    put("appVersion", "1.0.0")
                    put("permissions", JsonArray(PERMISSIONS.map { JsonPrimitive(it) }))
                    put(
                        "localizedAppNames",
                        buildJsonObject {
                            put("", "LG Remote+")
                        }
                    )
                }
            )
        }
    }
}
