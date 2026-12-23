package com.lgremoteplus.discovery

import android.content.Context
import android.net.wifi.WifiManager
import com.lgremoteplus.data.TvDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.InetAddress
import java.net.MulticastSocket
import java.net.SocketTimeoutException
import java.nio.charset.StandardCharsets

class SsdpDiscoveryClient(
    private val context: Context,
    private val descriptionFetcher: TvDescriptionFetcher = TvDescriptionFetcher(),
    private val onLog: (String) -> Unit = {}
) {
    suspend fun scan(timeoutMs: Int = 4000, onDeviceFound: (TvDevice) -> Unit) =
        withContext(Dispatchers.IO) {
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val multicastLock = wifiManager?.createMulticastLock("lg_remote_plus_ssdp")?.apply {
                setReferenceCounted(false)
                acquire()
            }

            var socket: MulticastSocket? = null
            val seenHosts = mutableSetOf<String>()
            val responsesToEnrich = mutableListOf<Pair<SsdpResponse, TvDevice>>()

            try {
                socket = MulticastSocket().apply {
                    soTimeout = 500
                    reuseAddress = true
                }
                val group = InetAddress.getByName(SsdpParser.MULTICAST_ADDRESS)

                for (target in SsdpParser.SEARCH_TARGETS) {
                    val payload = SsdpParser.buildMSearchPayload(target)
                    val bytes = payload.toByteArray(StandardCharsets.UTF_8)
                    val packet = DatagramPacket(bytes, bytes.size, group, SsdpParser.MULTICAST_PORT)
                    runCatching { socket.send(packet) }
                        .onFailure { onLog("SSDP send failed for $target: ${it.message}") }
                }

                val buffer = ByteArray(4096)
                val deadline = System.currentTimeMillis() + timeoutMs.coerceIn(1500, 12000)

                while (System.currentTimeMillis() < deadline) {
                    val receivePacket = DatagramPacket(buffer, buffer.size)
                    try {
                        socket.receive(receivePacket)
                        val senderIp = receivePacket.address?.hostAddress ?: continue
                        val raw = String(receivePacket.data, 0, receivePacket.length, StandardCharsets.UTF_8)
                        val parsed = SsdpParser.parseResponse(raw, senderIp) ?: continue
                        if (!SsdpParser.isLikelyLgWebOs(parsed)) continue
                        if (seenHosts.add(senderIp)) {
                            val fallback = SsdpParser.toFallbackTvDevice(parsed)
                            onDeviceFound(fallback)
                            responsesToEnrich += parsed to fallback
                        }
                    } catch (_: SocketTimeoutException) {
                        // Continue waiting until deadline
                    }
                }
            } catch (e: Exception) {
                onLog("SSDP scan error: ${e.message}")
            } finally {
                runCatching { socket?.close() }
                runCatching {
                    if (multicastLock?.isHeld == true) {
                        multicastLock.release()
                    }
                }
            }

            // Enrich friendly name / model metadata via UPnP device XML
            for ((response, fallback) in responsesToEnrich) {
                val loc = response.location ?: continue
                val enriched = descriptionFetcher.fetch(loc, response.sourceIp, fallback.id)
                if (enriched != null) {
                    onDeviceFound(enriched)
                }
            }
        }
}
