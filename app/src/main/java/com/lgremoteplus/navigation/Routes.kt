package com.lgremoteplus.navigation

sealed class Route(val route: String) {
    data object Welcome : Route("welcome")
    data object Discovery : Route("discovery")
    data object Pairing : Route("pairing")
    data object Remote : Route("remote")
    data object Keyboard : Route("keyboard")
    data object Apps : Route("apps")
    data object TvSettings : Route("tv_settings")
    data object AboutDiagnostics : Route("about_diagnostics")
}
