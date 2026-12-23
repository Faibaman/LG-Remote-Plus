package com.lgremoteplus.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "lg_remote_plus_prefs")

class PreferencesStore(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val keyPairedTvs = stringPreferencesKey("paired_tvs_json")
    private val keyActiveTvId = stringPreferencesKey("active_tv_id")
    private val keySettings = stringPreferencesKey("app_settings_json")

    val pairedTvsFlow: Flow<List<PairedTv>> = context.dataStore.data.map { prefs ->
        val raw = prefs[keyPairedTvs] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<PairedTv>>(raw) }.getOrDefault(emptyList())
    }

    val activeTvIdFlow: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[keyActiveTvId]
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val raw = prefs[keySettings] ?: return@map AppSettings()
        runCatching { json.decodeFromString<AppSettings>(raw) }.getOrDefault(AppSettings())
    }

    suspend fun getPairedTvs(): List<PairedTv> = pairedTvsFlow.first()

    suspend fun savePairedTvs(tvs: List<PairedTv>) {
        context.dataStore.edit { prefs ->
            prefs[keyPairedTvs] = json.encodeToString(tvs)
        }
    }

    suspend fun saveActiveTvId(tvId: String?) {
        context.dataStore.edit { prefs ->
            if (tvId == null) prefs.remove(keyActiveTvId)
            else prefs[keyActiveTvId] = tvId
        }
    }

    suspend fun saveSettings(settings: AppSettings) {
        context.dataStore.edit { prefs ->
            prefs[keySettings] = json.encodeToString(settings)
        }
    }
}
