package com.lgremoteplus.network

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

sealed interface SsapIncomingMessage {
    val id: String?

    data class Response(
        override val id: String?,
        val payload: JsonObject
    ) : SsapIncomingMessage

    data class Registered(
        override val id: String?,
        val clientKey: String?,
        val payload: JsonObject
    ) : SsapIncomingMessage

    data class Error(
        override val id: String?,
        val error: String,
        val payload: JsonObject
    ) : SsapIncomingMessage

    data class Unknown(
        override val id: String?,
        val type: String?,
        val raw: String
    ) : SsapIncomingMessage
}

object SsapProtocol {
    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    fun buildRegisterMessage(id: String, payload: JsonObject): String {
        val message = buildJsonObject {
            put("type", "register")
            put("id", id)
            put("payload", payload)
        }
        return message.toString()
    }

    fun buildRequestMessage(id: String, uri: String, payload: JsonObject? = null): String {
        val message = buildJsonObject {
            put("type", "request")
            put("id", id)
            put("uri", uri)
            if (payload != null) {
                put("payload", payload)
            }
        }
        return message.toString()
    }

    fun buildSubscribeMessage(id: String, uri: String, payload: JsonObject? = null): String {
        val message = buildJsonObject {
            put("type", "subscribe")
            put("id", id)
            put("uri", uri)
            if (payload != null) {
                put("payload", payload)
            }
        }
        return message.toString()
    }

    fun parseIncoming(raw: String): SsapIncomingMessage {
        val root = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()
            ?: return SsapIncomingMessage.Unknown(id = null, type = null, raw = raw)

        val type = root["type"]?.jsonPrimitive?.contentOrNull
        val id = root["id"]?.jsonPrimitive?.contentOrNull
        val payload = (root["payload"] as? JsonObject) ?: JsonObject(emptyMap())

        return when (type) {
            "registered" -> {
                val clientKey = payload["client-key"]?.let { element: JsonElement ->
                    if (element is JsonNull) null else (element as? JsonPrimitive)?.contentOrNull
                }
                SsapIncomingMessage.Registered(id = id, clientKey = clientKey, payload = payload)
            }

            "response" -> SsapIncomingMessage.Response(id = id, payload = payload)

            "error" -> {
                val errorText = root["error"]?.jsonPrimitive?.contentOrNull
                    ?: payload["errorText"]?.jsonPrimitive?.contentOrNull
                    ?: "Unknown SSAP error"
                SsapIncomingMessage.Error(id = id, error = errorText, payload = payload)
            }

            else -> SsapIncomingMessage.Unknown(id = id, type = type, raw = raw)
        }
    }

    /**
     * Redacts sensitive fields (client keys and pointer socket tokens) before logging.
     */
    fun sanitizeForLog(message: String): String {
        var result = message
        result = result.replace(
            Regex("\"client-key\"\\s*:\\s*\"[^\"]+\"", RegexOption.IGNORE_CASE),
            "\"client-key\":\"[REDACTED]\""
        )
        result = result.replace(
            Regex("/resources/[A-Za-z0-9_-]+/"),
            "/resources/[REDACTED]/"
        )
        return result
    }

    /**
     * Formats a pointer socket button command according to the webOS pointer input protocol.
     */
    fun buildPointerButtonFrame(buttonName: String): String {
        return "type:button\nname:${buttonName.trim().uppercase()}\n\n"
    }
}
