package com.victorious.taskbar.audio

import org.junit.Assert.assertEquals
import org.junit.Test

class ConnectActionTest {
    @Test fun roundTrip() {
        listOf(ConnectAction.None, ConnectAction.StartMenu, ConnectAction.OpenApp("com.spotify.music")).forEach {
            assertEquals(it, ConnectAction.decode(ConnectAction.encode(it)))
        }
    }

    @Test fun badValuesFallBackToNone() {
        assertEquals(ConnectAction.None, ConnectAction.decode(null))
        assertEquals(ConnectAction.None, ConnectAction.decode("app:"))
        assertEquals(ConnectAction.None, ConnectAction.decode("reboot"))
    }
}
