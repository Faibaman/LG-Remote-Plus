package com.lgremoteplus.discovery

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SsdpParserTest {

    @Test
    fun buildMSearchPayload_containsRequiredHeaders() {
        val payload = SsdpParser.buildMSearchPayload("urn:lge-com:service:webos-second-screen:1", mxSeconds = 3)
        assertTrue(payload.startsWith("M-SEARCH * HTTP/1.1\r\n"))
        assertTrue(payload.contains("HOST: 239.255.255.250:1900\r\n"))
        assertTrue(payload.contains("MAN: \"ssdp:discover\"\r\n"))
        assertTrue(payload.contains("MX: 3\r\n"))
        assertTrue(payload.contains("ST: urn:lge-com:service:webos-second-screen:1\r\n"))
        assertTrue(payload.endsWith("\r\n\r\n"))
    }

    @Test
    fun parseResponse_validWebOsPacket_extractsHeadersAndDetectsLg() {
        val raw = """
            HTTP/1.1 200 OK
            CACHE-CONTROL: max-age=1800
            LOCATION: http://192.168.1.42:1716/
            SERVER: WebOS/4.10.0 UPnP/1.0 LGE/1.0
            ST: urn:lge-com:service:webos-second-screen:1
            USN: uuid:12345678-abcd-ef00-1111-222233334444::urn:lge-com:service:webos-second-screen:1
        """.trimIndent().replace("\n", "\r\n")

        val parsed = SsdpParser.parseResponse(raw, "192.168.1.42")
        assertNotNull(parsed)
        assertTrue(SsdpParser.isLikelyLgWebOs(parsed!!))

        val device = SsdpParser.toFallbackTvDevice(parsed)
        assertEquals("12345678-abcd-ef00-1111-222233334444", device.id)
        assertEquals("192.168.1.42", device.host)
        assertTrue(device.isWebOsConfirmed)
    }

    @Test
    fun parseResponse_nonLgDevice_returnsFalseForHeuristic() {
        val raw = """
            HTTP/1.1 200 OK
            SERVER: Linux/5.4 UPnP/1.0 MiniDLNA/1.3.0
            ST: urn:schemas-upnp-org:device:MediaServer:1
            USN: uuid:aaaabbbb::urn:schemas-upnp-org:device:MediaServer:1
        """.trimIndent().replace("\n", "\r\n")

        val parsed = SsdpParser.parseResponse(raw, "192.168.1.99")
        assertNotNull(parsed)
        assertFalse(SsdpParser.isLikelyLgWebOs(parsed!!))
    }

    @Test
    fun parseResponse_invalidHttpStatus_returnsNull() {
        val raw = "HTTP/1.1 404 Not Found\r\nSERVER: Test\r\n\r\n"
        assertNull(SsdpParser.parseResponse(raw, "192.168.1.10"))
    }

    @Test
    fun parseUpnpDescriptionXml_extractsFriendlyNameAndModel() {
        val xml = """
            <?xml version="1.0"?>
            <root>
              <device>
                <friendlyName>[LG] webOS TV OLED55C2</friendlyName>
                <manufacturer>LG Electronics</manufacturer>
                <modelName>OLED55C2PUA</modelName>
                <modelDescription>LG webOS Smart TV</modelDescription>
                <UDN>uuid:99887766-5544-3322-1100-aabbccddeeff</UDN>
              </device>
            </root>
        """.trimIndent()

        val device = SsdpParser.parseUpnpDescriptionXml(xml, "192.168.1.50", "fallback")
        assertNotNull(device)
        assertEquals("[LG] webOS TV OLED55C2", device!!.name)
        assertEquals("OLED55C2PUA", device.modelName)
        assertEquals("99887766-5544-3322-1100-aabbccddeeff", device.id)
        assertTrue(device.isWebOsConfirmed)
    }

    @Test
    fun isValidHostOrIp_validatesAddressesProperly() {
        assertTrue(SsdpParser.isValidHostOrIp("192.168.1.50"))
        assertTrue(SsdpParser.isValidHostOrIp("10.0.0.12"))
        assertFalse(SsdpParser.isValidHostOrIp(""))
        assertFalse(SsdpParser.isValidHostOrIp("999.168.1.1"))
        assertFalse(SsdpParser.isValidHostOrIp("http://192.168.1.50"))
        assertFalse(SsdpParser.isValidHostOrIp("192.168.1.50/test"))
    }
}
