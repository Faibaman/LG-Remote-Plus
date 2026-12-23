package com.lgremoteplus.discovery

import com.lgremoteplus.data.DiscoverySource
import com.lgremoteplus.data.TvDevice
import java.net.InetAddress

data class SsdpResponse(
    val sourceIp: String,
    val headers: Map<String, String>
) {
    val location: String? get() = headers["location"]
    val server: String? get() = headers["server"]
    val usn: String? get() = headers["usn"]
    val st: String? get() = headers["st"]
}

object SsdpParser {
    const val MULTICAST_ADDRESS = "239.255.255.250"
    const val MULTICAST_PORT = 1900

    /**
     * Search targets commonly answered by LG webOS TVs.
     * Note: older LG NetCast TVs respond to UPnP rootdevice/MediaRenderer as well;
     * we distinguish webOS by SSAP port reachability and UPnP model/server headers.
     */
    val SEARCH_TARGETS = listOf(
        "urn:lge-com:service:webos-second-screen:1",
        "urn:dial-multiscreen-org:service:dial:1",
        "urn:schemas-upnp-org:device:MediaRenderer:1"
    )

    fun buildMSearchPayload(searchTarget: String, mxSeconds: Int = 2): String {
        return buildString {
            append("M-SEARCH * HTTP/1.1\r\n")
            append("HOST: $MULTICAST_ADDRESS:$MULTICAST_PORT\r\n")
            append("MAN: \"ssdp:discover\"\r\n")
            append("MX: $mxSeconds\r\n")
            append("ST: $searchTarget\r\n")
            append("\r\n")
        }
    }

    fun parseResponse(rawPacket: String, sourceIp: String): SsdpResponse? {
        val lines = rawPacket.split("\r\n", "\n").filter { it.isNotBlank() }
        if (lines.isEmpty()) return null
        val startLine = lines.first().trim()
        if (!startLine.startsWith("HTTP/1.1 200", ignoreCase = true) &&
            !startLine.startsWith("HTTP/1.0 200", ignoreCase = true) &&
            !startLine.startsWith("NOTIFY", ignoreCase = true)
        ) {
            return null
        }

        val headers = mutableMapOf<String, String>()
        for (i in 1 until lines.size) {
            val line = lines[i]
            val colonIndex = line.indexOf(':')
            if (colonIndex > 0) {
                val key = line.substring(0, colonIndex).trim().lowercase()
                val value = line.substring(colonIndex + 1).trim()
                headers[key] = value
            }
        }
        if (headers.isEmpty()) return null
        return SsdpResponse(sourceIp = sourceIp, headers = headers)
    }

    fun isLikelyLgWebOs(response: SsdpResponse): Boolean {
        val st = response.st.orEmpty().lowercase()
        val usn = response.usn.orEmpty().lowercase()
        val server = response.server.orEmpty().lowercase()
        val location = response.location.orEmpty().lowercase()

        return st.contains("webos-second-screen") ||
            usn.contains("webos") ||
            server.contains("webos") ||
            server.contains("lg") ||
            usn.contains("lge") ||
            location.contains("lge")
    }

    fun toFallbackTvDevice(response: SsdpResponse): TvDevice {
        val isWebOs = response.st.orEmpty().contains("webos-second-screen", ignoreCase = true) ||
            response.usn.orEmpty().contains("webos", ignoreCase = true) ||
            response.server.orEmpty().contains("webos", ignoreCase = true)
        val stableId = response.usn
            ?.substringBefore("::")
            ?.removePrefix("uuid:")
            ?.takeIf { it.isNotBlank() }
            ?: "ip_${response.sourceIp}"
        val label = if (isWebOs) "LG webOS TV (${response.sourceIp})" else "LG Smart TV (${response.sourceIp})"
        return TvDevice(
            id = stableId,
            name = label,
            host = response.sourceIp,
            port = 3001,
            manufacturer = if (isLikelyLgWebOs(response)) "LG Electronics" else null,
            source = DiscoverySource.SSDP,
            isWebOsConfirmed = isWebOs
        )
    }

    fun parseUpnpDescriptionXml(xml: String, host: String, fallbackId: String): TvDevice? {
        fun extractTag(tag: String): String? {
            val regex = Regex("<$tag(?:\\s[^>]*)?>([^<]+)</$tag>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            return regex.find(xml)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
        }

        val friendlyName = extractTag("friendlyName")
        val manufacturer = extractTag("manufacturer")
        val modelName = extractTag("modelName")
        val modelDescription = extractTag("modelDescription")
        val udn = extractTag("UDN")?.removePrefix("uuid:")

        val combined = listOfNotNull(friendlyName, manufacturer, modelName, modelDescription)
            .joinToString(" ")
            .lowercase()

        val looksLg = combined.contains("lg") ||
            combined.contains("webos") ||
            combined.contains("oled") ||
            combined.contains("nanocell") ||
            combined.contains("qned")
        if (!looksLg && friendlyName == null) return null

        val isWebOs = combined.contains("webos")
        return TvDevice(
            id = udn ?: fallbackId,
            name = friendlyName ?: modelName ?: "LG Smart TV ($host)",
            host = host,
            port = 3001,
            modelName = modelName,
            manufacturer = manufacturer,
            source = DiscoverySource.SSDP,
            isWebOsConfirmed = isWebOs
        )
    }

    fun isValidHostOrIp(input: String): Boolean {
        val trimmed = input.trim()
        if (trimmed.isEmpty() || trimmed.contains("://") || trimmed.contains("/") || trimmed.contains(" ")) {
            return false
        }
        val ipv4 = Regex("^((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)$")
        if (ipv4.matches(trimmed)) return true
        // Allow valid RFC 1123 LAN hostnames (e.g. LGwebOSTV.local)
        val hostname = Regex("^[A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?(\\.[A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?)*$")
        return hostname.matches(trimmed) && runCatching { InetAddress.getByName(trimmed) }.isSuccess
    }
}
