package com.victorious.taskbar.audio

import android.media.AudioDeviceInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HeadsetClassifierTest {
    private val speaker = AudioDev(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, isSource = false, isSink = true)
    private val builtinMic = AudioDev(AudioDeviceInfo.TYPE_BUILTIN_MIC, isSource = true, isSink = false)

    @Test fun phoneAloneIsNotAHeadset() =
        assertEquals(HeadsetState.NONE, HeadsetClassifier.classify(listOf(speaker, builtinMic)))

    @Test fun wiredHeadsetHasMic() {
        val s = HeadsetClassifier.classify(listOf(speaker, AudioDev(AudioDeviceInfo.TYPE_WIRED_HEADSET, false, true)))
        assertTrue(s.connected); assertEquals(HeadsetKind.WIRED, s.kind); assertTrue(s.hasMic)
    }

    @Test fun wiredHeadphonesHaveNoMic() {
        val s = HeadsetClassifier.classify(listOf(AudioDev(AudioDeviceInfo.TYPE_WIRED_HEADPHONES, false, true)))
        assertTrue(s.connected); assertFalse(s.hasMic)
    }

    @Test fun bluetoothMusicOnlyHasNoMic() {
        val s = HeadsetClassifier.classify(listOf(AudioDev(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, false, true, "Buds")))
        assertEquals(HeadsetKind.BLUETOOTH, s.kind); assertFalse(s.hasMic); assertEquals("Buds", s.name)
    }

    @Test fun bluetoothScoInputMeansMic() {
        val s = HeadsetClassifier.classify(listOf(
            AudioDev(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, false, true, "Buds"),
            AudioDev(AudioDeviceInfo.TYPE_BLUETOOTH_SCO, true, false, "Buds"),
        ))
        assertTrue(s.hasMic)
    }

    @Test fun wiredWinsOverBluetooth() {
        val s = HeadsetClassifier.classify(listOf(
            AudioDev(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, false, true, "Buds"),
            AudioDev(AudioDeviceInfo.TYPE_WIRED_HEADPHONES, false, true),
        ))
        assertEquals(HeadsetKind.WIRED, s.kind)
    }

    @Test fun transitionsOnlyOnEdges() {
        val on = HeadsetState(true, HeadsetKind.WIRED, true)
        assertTrue(HeadsetClassifier.transition(HeadsetState.NONE, on) is HeadsetEvent.Connected)
        assertEquals(HeadsetEvent.Disconnected, HeadsetClassifier.transition(on, HeadsetState.NONE))
        assertNull(HeadsetClassifier.transition(on, on.copy(name = "x")))
        assertNull(HeadsetClassifier.transition(HeadsetState.NONE, HeadsetState.NONE))
    }

    @Test fun trayLabel() {
        assertEquals("", HeadsetClassifier.trayLabel(HeadsetState.NONE))
        assertEquals("🎧 mic", HeadsetClassifier.trayLabel(HeadsetState(true, HeadsetKind.WIRED, true)))
        assertEquals("🎧", HeadsetClassifier.trayLabel(HeadsetState(true, HeadsetKind.WIRED, false)))
    }
}
