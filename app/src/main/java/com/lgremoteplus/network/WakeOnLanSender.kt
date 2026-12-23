package com.lgremoteplus.network

import com.lgremoteplus.security.MacAddressValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

object WakeOnLanSender {
    const val DEFAULT_PORT = 9
    private const val MAGIC_PACKET_SIZE = 102 // 6 x 0xFF + 16 x 6-byte MAC

    /**
     * Builds a standard 102-byte Wake-on-LAN magic packet.
     */
    fun buildMagicPacket(macAddress: String): ByteArray {
        val macBytes = MacAddressValidator.toBytes(macAddress)
            ?: throw IllegalArgumentException("Invalid MAC address format: $macAddress")

        val packet = ByteArray(MAGIC_PACKET_SIZE)
        for (i in 0 until 6) {
            packet[i] = 0xFF.toByte()
        }
        var offset = 6
        repeat(16) {
            System.arraycopy(macBytes, 0, packet, offset, 6)
            offset += 6
        }
        return packet
    }

    /**
     * Sends a Wake-on-LAN magic packet to the subnet broadcast and global broadcast addresses.
     * Note: On LG webOS TVs, Wake-on-LAN requires "Turn On via Wi-Fi" / "Mobile TV On" enabled
     * in the TV's settings and depends on the TV's standby network hardware.
     */
    suspend fun send(
        macAddress: String,
        hostIpHint: String? = null,
        port: Int = DEFAULT_PORT,
        repeatCount: Int = 3
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = buildMagicPacket(macAddress)
            val targets = buildSet {
                add("255.255.255.255")
                if (!hostIpHint.isNullOrBlank()) {
                    val octets = hostIpHint.split(".")
                    if (octets.size == 4 && octets.all { it.toIntOrNull() in 0..255 }) {
                        add("${octets[0]}.${octets[1]}.${octets[2]}.255")
                    }
                }
            }

            DatagramSocket().use { socket ->
                socket.broadcast = true
                repeat(repeatCount.coerceIn(1, 5)) {
                    for (target in targets) {
                        val address = InetAddress.getByName(target)
                        val packet = DatagramPacket(payload, payload.size, address, port)
                        socket.send(packet)
                    }
                }
            }
        }
    }
}
