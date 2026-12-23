package com.lgremoteplus.applications

import com.lgremoteplus.data.AppLaunchResult
import com.lgremoteplus.data.TvApp
import com.lgremoteplus.network.SsapWebSocketClient
import com.lgremoteplus.remote.RemoteCommands
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class AppLauncherService(
    private val wsClient: SsapWebSocketClient
) {
    /**
     * Fetches installed apps from `listLaunchPoints`, falling back to `listApps` if needed.
     */
    suspend fun fetchApps(): Result<List<TvApp>> {
        val launchPointsResult = wsClient.request(RemoteCommands.URI_LIST_LAUNCH_POINTS, timeoutMs = 6000)
        if (launchPointsResult.isSuccess) {
            val parsed = AppCatalogParser.parseLaunchPoints(launchPointsResult.getOrThrow().payload)
            if (parsed.isNotEmpty()) {
                return Result.success(parsed)
            }
        }
        val listAppsResult = wsClient.request(RemoteCommands.URI_LIST_APPS, timeoutMs = 6000)
        return listAppsResult.map { AppCatalogParser.parseAppsList(it.payload) }
    }

    /**
     * Launches an app and clearly distinguishes unavailable apps from launch failures.
     */
    suspend fun launchApp(app: TvApp): AppLaunchResult {
        if (!app.isAvailable) {
            return AppLaunchResult.Unavailable(
                app = app,
                reason = "${app.title} is reported as hidden or unavailable on this TV."
            )
        }

        val result = wsClient.request(
            RemoteCommands.URI_LAUNCH_APP,
            buildJsonObject { put("id", app.id) },
            timeoutMs = 6000
        )

        return result.fold(
            onSuccess = { response ->
                val returnValue = response.payload["returnValue"]?.jsonPrimitive?.contentOrNull
                if (returnValue == "false") {
                    val errorText = response.payload["errorText"]?.jsonPrimitive?.contentOrNull
                        ?: "TV declined to launch ${app.title}."
                    val errorCode = response.payload["errorCode"]?.jsonPrimitive?.contentOrNull
                    classifyLaunchError(app, errorCode, errorText)
                } else {
                    AppLaunchResult.Success(app)
                }
            },
            onFailure = { error ->
                classifyLaunchError(app, null, error.message ?: "Unknown launch error")
            }
        )
    }

    companion object {
        fun classifyLaunchError(app: TvApp, errorCode: String?, errorMessage: String): AppLaunchResult {
            val lower = errorMessage.lowercase()
            val isUnavailable = lower.contains("not installed") ||
                lower.contains("not found") ||
                lower.contains("no such app") ||
                lower.contains("not exist") ||
                errorCode == "404" ||
                errorCode == "-101"
            return if (isUnavailable) {
                AppLaunchResult.Unavailable(
                    app = app,
                    reason = "${app.title} is not installed or unavailable on this TV ($errorMessage)."
                )
            } else {
                AppLaunchResult.LaunchFailed(
                    app = app,
                    code = errorCode,
                    reason = errorMessage
                )
            }
        }
    }
}
