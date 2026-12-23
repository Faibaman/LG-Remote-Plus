package com.lgremoteplus

import android.app.Application
import com.lgremoteplus.data.DiagnosticLevel
import com.lgremoteplus.data.PreferencesStore
import com.lgremoteplus.data.TvRepository
import com.lgremoteplus.discovery.DiscoveryService
import com.lgremoteplus.discovery.MdnsDiscoveryClient
import com.lgremoteplus.discovery.SsdpDiscoveryClient
import com.lgremoteplus.security.AndroidKeystoreSecureStorage
import com.lgremoteplus.settings.SettingsManager

class LGRemotePlusApp : Application() {
    lateinit var repository: TvRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val preferencesStore = PreferencesStore(this)
        val secureStorage = AndroidKeystoreSecureStorage(this)
        val settingsManager = SettingsManager(preferencesStore)

        var repoRef: TvRepository? = null
        val logCallback: (String) -> Unit = { msg ->
            repoRef?.log(DiagnosticLevel.INFO, "DISC", msg)
        }

        val ssdpClient = SsdpDiscoveryClient(context = this, onLog = logCallback)
        val mdnsClient = MdnsDiscoveryClient(context = this, onLog = logCallback)
        val discoveryService = DiscoveryService(ssdpClient, mdnsClient, onLog = logCallback)

        val repo = TvRepository(
            preferencesStore = preferencesStore,
            secureStorage = secureStorage,
            settingsManager = settingsManager,
            discoveryService = discoveryService
        )
        repoRef = repo
        repository = repo
    }
}
