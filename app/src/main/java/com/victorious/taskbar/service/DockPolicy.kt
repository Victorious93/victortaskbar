package com.victorious.taskbar.service

/** Only the app-search menu needs keyboard focus; the small handle never owns the full width. */
enum class DockSurface(val fullWidth: Boolean, val focusable: Boolean) {
    HANDLE(false, false), BAR(true, false), MENU(true, true),
}
enum class DockEvent { EXPAND, COLLAPSE, OPEN_MENU, CLOSE_MENU, LAUNCH_APP, HANDOFF, IDLE }

object DockPolicy {
    const val IDLE_MS = 8_000L
    fun initial(keepExpanded: Boolean) = if (keepExpanded) DockSurface.BAR else DockSurface.HANDLE

    fun next(surface: DockSurface, event: DockEvent, keepExpanded: Boolean): DockSurface = when (event) {
        DockEvent.EXPAND -> DockSurface.BAR
        DockEvent.COLLAPSE, DockEvent.HANDOFF -> DockSurface.HANDLE
        DockEvent.OPEN_MENU -> DockSurface.MENU
        DockEvent.CLOSE_MENU, DockEvent.LAUNCH_APP -> initial(keepExpanded)
        DockEvent.IDLE -> if (surface == DockSurface.BAR && !keepExpanded) DockSurface.HANDLE else surface
    }
}

/** User-tapped handoffs only: no prompt, screen context, app list, token or device authority. */
object FleetEntryPoints {
    const val ASSISTANT_PACKAGE = "ai.droidcommand.app"
    const val ASSISTANT_CLASS = "ai.droidcommand.app.ui.chat.AssistantPanelActivity"
    const val ASSISTANT_ACTION = "android.intent.action.ASSIST"
    const val LAUNCHER_PACKAGE = "com.victorious.launch"
    const val LAUNCHER_HOME_CLASS = "com.victorious.launch.launcher.HomeActivity"
}
