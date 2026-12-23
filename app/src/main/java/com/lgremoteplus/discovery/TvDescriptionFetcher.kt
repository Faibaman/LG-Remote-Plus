package com.lgremoteplus.discovery

import com.lgremoteplus.data.TvDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class TvDescriptionFetcher(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(1800, TimeUnit.MILLISECONDS)
        .readTimeout(1800, TimeUnit.MILLISECONDS)
        .build()
) {
    suspend fun fetch(locationUrl: String, host: String, fallbackId: String): TvDevice? =
        withContext(Dispatchers.IO) {
            if (!locationUrl.startsWith("http://", ignoreCase = true) &&
                !locationUrl.startsWith("https://", ignoreCase = true)
            ) {
                return@withContext null
            }
            runCatching {
                val request = Request.Builder().url(locationUrl).get().build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use null
                    val body = response.body?.string() ?: return@use null
                    SsdpParser.parseUpnpDescriptionXml(body, host, fallbackId)
                }
            }.getOrNull()
        }
}
