package com.lgremoteplus.applications

import com.lgremoteplus.data.AppLaunchResult
import com.lgremoteplus.data.TvApp
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLauncherTest {

    @Test
    fun parseLaunchPoints_parsesAvailableAndHiddenApps() {
        val raw = """
            {
              "launchPoints": [
                {"id": "netflix", "title": "Netflix", "systemApp": false, "removable": true, "visible": true, "available": true},
                {"id": "youtube.leanback.v4", "title": "YouTube", "systemApp": false, "removable": true, "visible": true, "hidden": true}
              ]
            }
        """.trimIndent()
        val payload = Json.parseToJsonElement(raw).jsonObject
        val apps = AppCatalogParser.parseLaunchPoints(payload)

        assertEquals(2, apps.size)
        assertEquals("Netflix", apps[0].title)
        assertTrue(apps[0].isAvailable)
        assertEquals("YouTube", apps[1].title)
        assertFalse(apps[1].isAvailable)
    }

    @Test
    fun classifyLaunchError_distinguishesUnavailableFromLaunchFailure() {
        val app = TvApp(id = "com.example.app", title = "Example")

        val notFound = AppLauncherService.classifyLaunchError(app, "404", "App not installed")
        assertTrue(notFound is AppLaunchResult.Unavailable)

        val genericFail = AppLauncherService.classifyLaunchError(app, "500", "TV rejected request due to state")
        assertTrue(genericFail is AppLaunchResult.LaunchFailed)
        assertEquals("500", (genericFail as AppLaunchResult.LaunchFailed).code)
    }
}
