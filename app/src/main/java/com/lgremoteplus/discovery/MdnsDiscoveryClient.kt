package com.lgremoteplus.discovery

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import com.lgremoteplus.data.DiscoverySource
import com.lgremoteplus.data.TvDevice
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

/**
 * Discovers TVs advertising mDNS services on local Wi-Fi where supported.
 * LG webOS TVs primarily use SSDP, though newer models may also advertise DIAL / AirPlay / webOS mDNS records.
 */
class MdnsDiscoveryClient(
    context: Context,
    private val onLog: (String) -> Unit = {}
) {
    private val nsdManager = context.applicationContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val serviceTypes = listOf("_webos._tcp.", "_lgsmarttv._tcp.", "_googlecast._tcp.")

    suspend fun scan(timeoutMs: Int = 3500, onDeviceFound: (TvDevice) -> Unit) =
        withContext(Dispatchers.IO) {
            val manager = nsdManager ?: return@withContext
            val listeners = mutableListOf<NsdManager.DiscoveryListener>()

            serviceTypes.forEach { serviceType ->
                val listener = object : NsdManager.DiscoveryListener {
                    override fun onDiscoveryStarted(regType: String) {}
                    override fun onDiscoveryStopped(serviceType: String) {}
                    override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                        onLog("mDNS start failed for $serviceType (code=$errorCode)")
                    }
                    override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
                    override fun onServiceLost(serviceInfo: NsdServiceInfo) {}

                    override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                        val name = serviceInfo.serviceName ?: return
                        if (!name.contains("lg", ignoreCase = true) &&
                            !name.contains("webos", ignoreCase = true) &&
                            !serviceType.contains("webos", ignoreCase = true) &&
                            !serviceType.contains("lg", ignoreCase = true)
                        ) {
                            return
                        }
                        runCatching {
                            @Suppress("DEPRECATION")
                            manager.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                                override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {}
                                override fun onServiceResolved(resolved: NsdServiceInfo) {
                                    @Suppress("DEPRECATION")
                                    val host = resolved.host?.hostAddress ?: return
                                    val isWebOs = serviceType.contains("webos", ignoreCase = true) ||
                                        resolved.serviceName.contains("webos", ignoreCase = true)
                                    val device = TvDevice(
                                        id = "mdns_${host}_${resolved.serviceName}",
                                        name = resolved.serviceName.ifBlank { "LG Smart TV ($host)" },
                                        host = host,
                                        port = if (resolved.port in listOf(3000, 3001)) resolved.port else 3001,
                                        manufacturer = "LG Electronics",
                                        source = DiscoverySource.MDNS,
                                        isWebOsConfirmed = isWebOs
                                    )
                                    onDeviceFound(device)
                                }
                            })
                        }
                    }
                }
                listeners += listener
                runCatching {
                    manager.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, listener)
                }.onFailure {
                    onLog("mDNS discover error for $serviceType: ${it.message}")
                }
            }

            delay(timeoutMs.coerceIn(1500, 10000).toLong())

            listeners.forEach { listener ->
                runCatching { manager.stopServiceDiscovery(listener) }
            }
        }
}
