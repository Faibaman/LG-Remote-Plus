package com.lgremoteplus.applications

import com.lgremoteplus.data.TvApp
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

object AppCatalogParser {

    fun parseLaunchPoints(payload: JsonObject): List<TvApp> {
        val points = payload["launchPoints"] as? JsonArray ?: return emptyList()
        return points.mapNotNull { element ->
            val obj = runCatching { element.jsonObject }.getOrNull() ?: return@mapNotNull null
            val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val title = obj["title"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: id
            val systemApp = obj["systemApp"]?.jsonPrimitive?.booleanOrNull ?: false
            val removable = obj["removable"]?.jsonPrimitive?.booleanOrNull ?: true
            val visible = obj["visible"]?.jsonPrimitive?.booleanOrNull ?: true
            val available = obj["available"]?.jsonPrimitive?.booleanOrNull
                ?: !(obj["hidden"]?.jsonPrimitive?.booleanOrNull ?: false)
            TvApp(
                id = id,
                title = title,
                launchPointId = obj["launchPointId"]?.jsonPrimitive?.contentOrNull,
                vendor = obj["vendor"]?.jsonPrimitive?.contentOrNull,
                type = obj["type"]?.jsonPrimitive?.contentOrNull,
                isSystemApp = systemApp && !removable,
                isVisible = visible,
                isAvailable = available
            )
        }.sortedWith(compareByDescending<TvApp> { it.isAvailable }.thenBy { it.title.lowercase() })
    }

    fun parseAppsList(payload: JsonObject): List<TvApp> {
        val apps = payload["apps"] as? JsonArray ?: return emptyList()
        return apps.mapNotNull { element ->
            val obj = runCatching { element.jsonObject }.getOrNull() ?: return@mapNotNull null
            val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val title = obj["title"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: id
            val visible = obj["visible"]?.jsonPrimitive?.booleanOrNull ?: true
            val hidden = obj["hidden"]?.jsonPrimitive?.booleanOrNull ?: false
            TvApp(
                id = id,
                title = title,
                vendor = obj["vendor"]?.jsonPrimitive?.contentOrNull,
                type = obj["type"]?.jsonPrimitive?.contentOrNull,
                isSystemApp = obj["systemApp"]?.jsonPrimitive?.booleanOrNull ?: false,
                isVisible = visible,
                isAvailable = !hidden
            )
        }.sortedWith(compareByDescending<TvApp> { it.isAvailable }.thenBy { it.title.lowercase() })
    }
}
