package com.lgremoteplus.remote

/**
 * Real LG webOS SSAP URIs and Pointer Input Socket button identifiers.
 * Every button exposed in the UI maps to an actual protocol command below.
 */
object RemoteCommands {
    // System / Power
    const val URI_TURN_OFF = "ssap://system/turnOff"
    const val URI_SYSTEM_INFO = "ssap://system/getSystemInfo"
    const val URI_SW_INFO = "ssap://com.webos.service.update/getCurrentSWInformation"
    const val URI_SERVICE_LIST = "ssap://api/getServiceList"

    // Audio
    const val URI_VOLUME_UP = "ssap://audio/volumeUp"
    const val URI_VOLUME_DOWN = "ssap://audio/volumeDown"
    const val URI_GET_VOLUME = "ssap://audio/getVolume"
    const val URI_SET_MUTE = "ssap://audio/setMute"

    // Media playback
    const val URI_MEDIA_PLAY = "ssap://media.controls/play"
    const val URI_MEDIA_PAUSE = "ssap://media.controls/pause"
    const val URI_MEDIA_REWIND = "ssap://media.controls/rewind"
    const val URI_MEDIA_FAST_FORWARD = "ssap://media.controls/fastForward"

    // External inputs
    const val URI_GET_INPUT_LIST = "ssap://tv/getExternalInputList"
    const val URI_SWITCH_INPUT = "ssap://tv/switchInput"

    // Pointer input socket (required for D-pad / OK / Back / Home / Menu)
    const val URI_GET_POINTER_SOCKET = "ssap://com.webos.service.networkinput/getPointerInputSocket"

    // Keyboard / IME
    const val URI_IME_REGISTER = "ssap://com.webos.service.ime/registerRemoteKeyboard"
    const val URI_IME_INSERT_TEXT = "ssap://com.webos.service.ime/insertText"
    const val URI_IME_DELETE_CHARS = "ssap://com.webos.service.ime/deleteCharacters"
    const val URI_IME_SEND_ENTER = "ssap://com.webos.service.ime/sendEnterKey"

    // Applications
    const val URI_LIST_LAUNCH_POINTS = "ssap://com.webos.applicationManager/listLaunchPoints"
    const val URI_LIST_APPS = "ssap://com.webos.applicationManager/listApps"
    const val URI_LAUNCH_APP = "ssap://system.launcher/launch"

    // Pointer button names (exact LG webOS networkinput names)
    const val BTN_UP = "UP"
    const val BTN_DOWN = "DOWN"
    const val BTN_LEFT = "LEFT"
    const val BTN_RIGHT = "RIGHT"
    const val BTN_ENTER = "ENTER"
    const val BTN_BACK = "BACK"
    const val BTN_HOME = "HOME"
    const val BTN_MENU = "MENU"
    const val BTN_EXIT = "EXIT"
    const val BTN_INFO = "INFO"
}
