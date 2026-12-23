package com.lgremoteplus.pairing

import com.lgremoteplus.data.PairingState
import com.lgremoteplus.data.ProtocolMode
import com.lgremoteplus.data.TvDevice
import com.lgremoteplus.network.SsapIncomingMessage
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PairingStateReducerTest {

    private val sampleDevice = TvDevice(
        id = "tv-uuid-1",
        name = "Living Room LG",
        host = "192.168.1.50",
        port = 3001,
        isWebOsConfirmed = true
    )

    @Test
    fun promptResponse_transitionsToAwaitingTvApproval() {
        val next = PairingStateReducer.reduce(
            current = PairingState.Connecting(sampleDevice.name, "wss://192.168.1.50:3001"),
            device = sampleDevice,
            scheme = "wss",
            port = 3001,
            protocolMode = ProtocolMode.AUTO,
            message = SsapIncomingMessage.Response(
                id = "register_1",
                payload = buildJsonObject { put("pairingType", "PROMPT") }
            ),
            hadExistingClientKey = false,
            observedCertFingerprint = "AA:BB"
        )
        assertTrue(next is PairingState.AwaitingTvApproval)
    }

    @Test
    fun registeredMessage_transitionsToPairedWithFingerprint() {
        val next = PairingStateReducer.reduce(
            current = PairingState.AwaitingTvApproval(sampleDevice.name, "wss://192.168.1.50:3001"),
            device = sampleDevice,
            scheme = "wss",
            port = 3001,
            protocolMode = ProtocolMode.AUTO,
            message = SsapIncomingMessage.Registered(
                id = "register_1",
                clientKey = "mock-client-key-123",
                payload = buildJsonObject { put("client-key", "mock-client-key-123") }
            ),
            hadExistingClientKey = false,
            observedCertFingerprint = "11:22:33"
        )
        assertTrue(next is PairingState.Paired)
        val tv = (next as PairingState.Paired).tv
        assertEquals("192.168.1.50", tv.host)
        assertEquals("11:22:33", tv.certFingerprintSha256)
        assertTrue(tv.hasStoredKey)
    }

    @Test
    fun rejectedWithoutExistingKey_transitionsToRejected() {
        val next = PairingStateReducer.reduce(
            current = PairingState.AwaitingTvApproval(sampleDevice.name, "wss://192.168.1.50:3001"),
            device = sampleDevice,
            scheme = "wss",
            port = 3001,
            protocolMode = ProtocolMode.WSS,
            message = SsapIncomingMessage.Error(
                id = "register_1",
                error = "403 rejected pairing",
                payload = buildJsonObject { }
            ),
            hadExistingClientKey = false,
            observedCertFingerprint = null
        )
        assertTrue(next is PairingState.Rejected)
    }

    @Test
    fun rejectedWithExistingKey_transitionsToExpired() {
        val next = PairingStateReducer.reduce(
            current = PairingState.Connecting(sampleDevice.name, "wss://192.168.1.50:3001"),
            device = sampleDevice,
            scheme = "wss",
            port = 3001,
            protocolMode = ProtocolMode.AUTO,
            message = SsapIncomingMessage.Error(
                id = "register_1",
                error = "403 rejected pairing",
                payload = buildJsonObject { }
            ),
            hadExistingClientKey = true,
            observedCertFingerprint = null
        )
        assertTrue(next is PairingState.Expired)
    }

    @Test
    fun manifestContainsExpectedPermissionsAndClientKey() {
        val payload = PairingManifest.buildRegisterPayload(clientKey = "abc123", forcePairing = false)
        assertTrue(payload.containsKey("client-key"))
        assertTrue(payload.containsKey("manifest"))
    }
}
