package com.lgremoteplus.discovery

import com.lgremoteplus.data.DiscoverySource
import com.lgremoteplus.data.TvDevice
import com.lgremoteplus.network.NetworkDiagnostics
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.ConcurrentHashMap

class DiscoveryService(
    private val ssdpClient: SsdpDiscoveryClient,
    private val mdnsClient: MdnsDiscoveryClient,
    private val onLog: (String) -> Unit = {}
) {
    private val deviceMap = ConcurrentHashMap<String, TvDevice>()

    private val _discoveredDevices = MutableStateFlow<List<TvDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<TvDevice>> = _discoveredDevices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    suspend fun discover(timeoutMs: Int = 4000) {
        if (_isScanning.value) return
        _isScanning.value = true
        onLog("Starting TV discovery (SSDP + mDNS, timeout=${timeoutMs}ms)")

        try {
            coroutineScope {
                val ssdpJob = async {
                    ssdpClient.scan(timeoutMs = timeoutMs) { device ->
                        mergeDevice(device)
                    }
                }
                val mdnsJob = async {
                    mdnsClient.scan(timeoutMs = (timeoutMs - 500).coerceAtLeast(1500)) { device ->
                        mergeDevice(device)
                    }
                }
                ssdpJob.await()
                mdnsJob.await()
            }
            // Confirm SSAP port reachability on discovered TVs
            val currentList = deviceMap.values.toList()
            for (tv in currentList) {
                val wss = NetworkDiagnostics.probePort(tv.host, 3001, timeoutMs = 1000)
                val ws = if (!wss.reachable) NetworkDiagnostics.probePort(tv.host, 3000, timeoutMs = 1000) else null
                val confirmedPort = when {
                    wss.reachable -> 3001
                    ws?.reachable == true -> 3000
                    else -> tv.port
                }
                val confirmedWebOs = tv.isWebOsConfirmed || wss.reachable || (ws?.reachable == true)
                mergeDevice(tv.copy(port = confirmedPort, isWebOsConfirmed = confirmedWebOs))
            }
            onLog("Discovery complete: ${deviceMap.size} device(s) found")
        } finally {
            _isScanning.value = false
        }
    }

    suspend fun createManualDevice(rawHost: String, displayName: String? = null): Result<TvDevice> {
        val host = rawHost.trim()
        if (!SsdpParser.isValidHostOrIp(host)) {
            return Result.failure(IllegalArgumentException("Enter a valid IPv4 address or hostname (for example 192.168.1.50)."))
        }
        val wss = NetworkDiagnostics.probePort(host, 3001, timeoutMs = 1500)
        val ws = if (!wss.reachable) NetworkDiagnostics.probePort(host, 3000, timeoutMs = 1500) else null
        val port = when {
            wss.reachable -> 3001
            ws?.reachable == true -> 3000
            else -> 3001
        }
        val device = TvDevice(
            id = "manual_$host",
            name = displayName?.takeIf { it.isNotBlank() } ?: "LG TV ($host)",
            host = host,
            port = port,
            source = DiscoverySource.MANUAL,
            isWebOsConfirmed = wss.reachable || (ws?.reachable == true)
        )
        mergeDevice(device)
        return Result.success(device)
    }

    fun clearDiscovered() {
        deviceMap.clear()
        _discoveredDevices.value = emptyList()
    }

    private fun mergeDevice(incoming: TvDevice) {
        deviceMap.compute(incoming.host) { _, existing ->
            if (existing == null) {
                incoming
            } else {
                existing.copy(
                    id = if (existing.id.startsWith("manual_") || existing.id.startsWith("mdns_")) incoming.id else existing.id,
                    name = if (incoming.name.contains("(") && !existing.name.contains("(")) existing.name else incoming.name,
                    port = incoming.port,
                    modelName = incoming.modelName ?: existing.modelName,
                    manufacturer = incoming.manufacturer ?: existing.manufacturer,
                    macAddress = incoming.macAddress ?: existing.macAddress,
                    isWebOsConfirmed = existing.isWebOsConfirmed || incoming.isWebOsConfirmed,
                    lastSeenEpochMs = System.currentTimeMillis()
                )
            }
        }
        _discoveredDevices.update {
            deviceMap.values.sortedWith(
                compareByDescending<TvDevice> { it.isWebOsConfirmed }.thenBy { it.name.lowercase() }
            )
        }
    }
}
