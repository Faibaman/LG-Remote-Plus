package com.lgremoteplus.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.lgremoteplus.data.PortProbeResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket

object NetworkDiagnostics {

    fun isOnWifiOrEthernet(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    fun getLocalIpv4Address(): String? {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            for (intf in interfaces) {
                if (!intf.isUp || intf.isLoopback) continue
                for (addr in intf.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                        return addr.hostAddress
                    }
                }
            }
            null
        }.getOrNull()
    }

    suspend fun probePort(host: String, port: Int, timeoutMs: Int = 1500): PortProbeResult =
        withContext(Dispatchers.IO) {
            val start = System.currentTimeMillis()
            try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(host, port), timeoutMs)
                }
                val latency = System.currentTimeMillis() - start
                PortProbeResult(
                    host = host,
                    port = port,
                    reachable = true,
                    latencyMs = latency,
                    detail = "Open (${latency}ms)"
                )
            } catch (e: Exception) {
                PortProbeResult(
                    host = host,
                    port = port,
                    reachable = false,
                    latencyMs = null,
                    detail = e.message?.take(80) ?: "Unreachable"
                )
            }
        }
}
