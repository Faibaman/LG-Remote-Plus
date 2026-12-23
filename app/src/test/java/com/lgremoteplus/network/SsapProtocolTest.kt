package com.lgremoteplus.network

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SsapProtocolTest {

    @Test
    fun buildRequestMessage_formatsValidJson() {
        val frame = SsapProtocol.buildRequestMessage(
            id = "cmd_1",
            uri = "ssap://audio/setMute",
            payload = buildJsonObject { put("mute", true) }
        )
        assertTrue(frame.contains("\"type\":\"request\""))
        assertTrue(frame.contains("\"id\":\"cmd_1\""))
        assertTrue(frame.contains("\"uri\":\"ssap://audio/setMute\""))
        assertTrue(frame.contains("\"mute\":true"))
    }

    @Test
    fun parseIncoming_registered_extractsClientKey() {
        val raw = """{"type":"registered","id":"reg_1","payload":{"client-key":"secret-token-xyz"}}"""
        val msg = SsapProtocol.parseIncoming(raw)
        assertTrue(msg is SsapIncomingMessage.Registered)
        assertEquals("secret-token-xyz", (msg as SsapIncomingMessage.Registered).clientKey)
    }

    @Test
    fun parseIncoming_error_extractsErrorMessage() {
        val raw = """{"type":"error","id":"cmd_2","error":"404 no such service","payload":{}}"""
        val msg = SsapProtocol.parseIncoming(raw)
        assertTrue(msg is SsapIncomingMessage.Error)
        assertEquals("404 no such service", (msg as SsapIncomingMessage.Error).error)
    }

    @Test
    fun parseIncoming_malformedJson_returnsUnknown() {
        val msg = SsapProtocol.parseIncoming("{not valid json")
        assertTrue(msg is SsapIncomingMessage.Unknown)
    }

    @Test
    fun sanitizeForLog_redactsClientKeyAndSocketToken() {
        val raw = """{"type":"registered","payload":{"client-key":"my-super-secret-key"}} ws://192.168.1.5:3000/resources/abc123_XYZ/netinput.pointer.sock"""
        val sanitized = SsapProtocol.sanitizeForLog(raw)
        assertFalse(sanitized.contains("my-super-secret-key"))
        assertFalse(sanitized.contains("abc123_XYZ"))
        assertTrue(sanitized.contains("[REDACTED]"))
    }

    @Test
    fun buildPointerButtonFrame_matchesWebOsFormat() {
        val frame = SsapProtocol.buildPointerButtonFrame("up")
        assertEquals("type:button\nname:UP\n\n", frame)
    }
}
