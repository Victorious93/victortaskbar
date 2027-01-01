package com.victorious.taskbar.service

import org.junit.Assert.*
import org.junit.Test

class DockPolicyTest {
    @Test fun startsCompactAndUsesNarrowNonFocusableWindow() {
        assertEquals(DockSurface.HANDLE, DockPolicy.initial(keepExpanded = false))
        assertFalse(DockSurface.HANDLE.fullWidth)
        assertFalse(DockSurface.HANDLE.focusable)
        assertTrue(DockSurface.BAR.fullWidth)
        assertFalse(DockSurface.BAR.focusable)
        assertTrue(DockSurface.MENU.focusable)
    }
    @Test fun normalDockCollapsesAfterLaunchOrIdleButMenuDoesNotTimeOut() {
        assertEquals(DockSurface.BAR, DockPolicy.next(DockSurface.HANDLE, DockEvent.EXPAND, false))
        assertEquals(DockSurface.HANDLE, DockPolicy.next(DockSurface.BAR, DockEvent.LAUNCH_APP, false))
        assertEquals(DockSurface.HANDLE, DockPolicy.next(DockSurface.BAR, DockEvent.IDLE, false))
        assertEquals(DockSurface.MENU, DockPolicy.next(DockSurface.MENU, DockEvent.IDLE, false))
    }
    @Test fun persistentDockStillAllowsExplicitCollapse() {
        assertEquals(DockSurface.BAR, DockPolicy.initial(true))
        assertEquals(DockSurface.BAR, DockPolicy.next(DockSurface.BAR, DockEvent.IDLE, true))
        assertEquals(DockSurface.BAR, DockPolicy.next(DockSurface.MENU, DockEvent.LAUNCH_APP, true))
        assertEquals(DockSurface.HANDLE, DockPolicy.next(DockSurface.BAR, DockEvent.COLLAPSE, true))
    }
    @Test fun assistantLauncherAndSettingsAlwaysGetOutOfTheWay() {
        for (surface in DockSurface.entries) {
            assertEquals(DockSurface.HANDLE, DockPolicy.next(surface, DockEvent.HANDOFF, true))
        }
        assertEquals("ai.droidcommand.app", FleetEntryPoints.ASSISTANT_PACKAGE)
        assertEquals("ai.droidcommand.app.ui.chat.AssistantPanelActivity", FleetEntryPoints.ASSISTANT_CLASS)
        assertEquals("android.intent.action.ASSIST", FleetEntryPoints.ASSISTANT_ACTION)
        assertEquals("com.victorious.launch", FleetEntryPoints.LAUNCHER_PACKAGE)
        assertEquals("com.victorious.launch.launcher.HomeActivity", FleetEntryPoints.LAUNCHER_HOME_CLASS)
    }
    @Test fun explicitSearchOpensMenuEvenFromHandle() {
        assertEquals(DockSurface.MENU, DockPolicy.next(DockSurface.HANDLE, DockEvent.OPEN_MENU, false))
        assertEquals(DockSurface.HANDLE, DockPolicy.next(DockSurface.MENU, DockEvent.CLOSE_MENU, false))
        assertEquals(DockSurface.BAR, DockPolicy.next(DockSurface.MENU, DockEvent.CLOSE_MENU, true))
    }
}
