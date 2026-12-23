package com.lgremoteplus.network

import com.lgremoteplus.security.MacAddressValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WakeOnLanAndMacTest {

    @Test
    fun macValidator_normalizesValidFormats() {
        assertEquals("AA:BB:CC:DD:EE:FF", MacAddressValidator.normalize("aa-bb-cc-dd-ee-ff"))
        assertEquals("AA:BB:CC:DD:EE:FF", MacAddressValidator.normalize("aabbccddeeff"))
        assertEquals("AA:BB:CC:DD:EE:FF", MacAddressValidator.normalize("AA:BB:CC:DD:EE:FF"))
        assertTrue(MacAddressValidator.isValid("00:11:22:33:44:55"))
    }

    @Test
    fun macValidator_rejectsInvalidFormats() {
        assertFalse(MacAddressValidator.isValid("ZZ:11:22:33:44:55"))
        assertFalse(MacAddressValidator.isValid("00:11:22"))
        assertNull(MacAddressValidator.normalize("invalid-mac"))
    }

    @Test
    fun buildMagicPacket_producesStandard102BytePayload() {
        val packet = WakeOnLanSender.buildMagicPacket("AA:BB:CC:DD:EE:FF")
        assertEquals(102, packet.size)
        for (i in 0 until 6) {
            assertEquals(0xFF.toByte(), packet[i])
        }
        val expectedMac = byteArrayOf(0xAA.toByte(), 0xBB.toByte(), 0xCC.toByte(), 0xDD.toByte(), 0xEE.toByte(), 0xFF.toByte())
        for (repeatIdx in 0 until 16) {
            val offset = 6 + repeatIdx * 6
            for (b in 0 until 6) {
                assertEquals(expectedMac[b], packet[offset + b])
            }
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun buildMagicPacket_invalidMac_throwsException() {
        WakeOnLanSender.buildMagicPacket("not-a-mac")
    }
}
