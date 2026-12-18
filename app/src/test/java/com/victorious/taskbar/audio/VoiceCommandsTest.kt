package com.victorious.taskbar.audio

import android.media.AudioDeviceInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VoiceCommandsTest {
    @Test fun openVerbs() {
        assertEquals(VoiceIntent.Open("spotify"), VoiceCommands.parse("Open Spotify"))
        assertEquals(VoiceIntent.Open("camera"), VoiceCommands.parse("launch the camera app."))
        assertEquals(VoiceIntent.Open("youtube music"), VoiceCommands.parse("go to  YouTube Music"))
    }

    @Test fun searchVerbsAndPlainText() {
        assertEquals(VoiceIntent.Search("notes"), VoiceCommands.parse("search for notes"))
        assertEquals(VoiceIntent.Search("calculator"), VoiceCommands.parse("Calculator"))
    }

    @Test fun emptyIsNull() {
        assertNull(VoiceCommands.parse("   "))
        assertNull(VoiceCommands.parse("open"))
        assertNull(VoiceCommands.parse("open "))
    }

    @Test fun matching() {
        val labels = listOf("YouTube", "YouTube Music", "Spotify", "Camera", "Google Camera")
        assertEquals(2, VoiceCommands.bestMatch("spotify", labels))
        assertEquals(0, VoiceCommands.bestMatch("you tube", labels))
        assertEquals(1, VoiceCommands.bestMatch("youtube music", labels))
        assertEquals(3, VoiceCommands.bestMatch("camera", labels))
        assertEquals(1, VoiceCommands.bestMatch("music", labels))
        assertNull(VoiceCommands.bestMatch("telegram", labels))
        assertNull(VoiceCommands.bestMatch("", labels))
    }

    @Test fun communicationDevicePrefersWiredThenBluetooth() {
        val speaker = AudioDev(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, false, true)
        val sco = AudioDev(AudioDeviceInfo.TYPE_BLUETOOTH_SCO, false, true)
        val wired = AudioDev(AudioDeviceInfo.TYPE_WIRED_HEADSET, false, true)
        assertEquals(2, HeadsetClassifier.pickCommunicationDevice(listOf(speaker, sco, wired)))
        assertEquals(1, HeadsetClassifier.pickCommunicationDevice(listOf(speaker, sco)))
        assertNull(HeadsetClassifier.pickCommunicationDevice(listOf(speaker)))
    }
}
