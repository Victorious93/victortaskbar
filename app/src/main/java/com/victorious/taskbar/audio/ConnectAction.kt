package com.victorious.taskbar.audio

/** What VictorTaskbar does when a headset connects. Off by default. */
sealed interface ConnectAction {
    data object None : ConnectAction
    data object StartMenu : ConnectAction
    data class OpenApp(val packageName: String) : ConnectAction

    companion object {
        fun encode(a: ConnectAction): String = when (a) {
            None -> "none"
            StartMenu -> "start_menu"
            is OpenApp -> "app:${a.packageName}"
        }

        /** Unknown or malformed values fall back to [None]. */
        fun decode(raw: String?): ConnectAction = when {
            raw == null || raw == "none" -> None
            raw == "start_menu" -> StartMenu
            raw.startsWith("app:") -> raw.removePrefix("app:").trim().let { if (it.isBlank()) None else OpenApp(it) }
            else -> None
        }
    }
}
