package com.victorious.taskbar.audio

import android.media.AudioDeviceInfo

/** How the headset is connected. Order is priority: a wired headset wins over Bluetooth. */
enum class HeadsetKind(val label: String) {
    WIRED("Wired"),
    USB("USB"),
    BLE("Bluetooth LE"),
    BLUETOOTH("Bluetooth"),
}

/** One audio device as reported by AudioManager.getDevices, reduced to what the classifier needs. */
data class AudioDev(val type: Int, val isSource: Boolean, val isSink: Boolean, val name: String = "")

/** What the tray shows. [hasMic] is true when a headset microphone is available as an input. */
data class HeadsetState(
    val connected: Boolean,
    val kind: HeadsetKind? = null,
    val hasMic: Boolean = false,
    val name: String = "",
) {
    companion object {
        val NONE = HeadsetState(connected = false)
    }
}

sealed interface HeadsetEvent {
    data class Connected(val state: HeadsetState) : HeadsetEvent
    data object Disconnected : HeadsetEvent
}

/**
 * Pure classification of the device list, so it can be unit-tested without a phone.
 * The type constants are compile-time ints from the SDK, so this runs on the JVM.
 */
object HeadsetClassifier {
    private fun kindOf(type: Int): HeadsetKind? = when (type) {
        AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> HeadsetKind.WIRED
        AudioDeviceInfo.TYPE_USB_HEADSET -> HeadsetKind.USB
        AudioDeviceInfo.TYPE_BLE_HEADSET -> HeadsetKind.BLE
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO, AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> HeadsetKind.BLUETOOTH
        else -> null
    }

    /** Types that carry a microphone when they show up as an input (source). */
    private val MIC_SOURCE_TYPES = setOf(
        AudioDeviceInfo.TYPE_WIRED_HEADSET,
        AudioDeviceInfo.TYPE_USB_HEADSET,
        AudioDeviceInfo.TYPE_BLE_HEADSET,
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
    )

    fun classify(devices: List<AudioDev>): HeadsetState {
        val headsetDevs = devices.mapNotNull { d -> kindOf(d.type)?.let { it to d } }
        if (headsetDevs.isEmpty()) return HeadsetState.NONE
        val (kind, primary) = headsetDevs.minBy { it.first.ordinal }
        val sameKind = headsetDevs.filter { it.first == kind }.map { it.second }
        // A wired *headset* (4-pole jack) has a mic by definition; headphones do not.
        val hasMic = sameKind.any { (it.isSource && it.type in MIC_SOURCE_TYPES) ||
            (it.isSink && it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET) }
        val name = sameKind.firstOrNull { it.name.isNotBlank() }?.name ?: primary.name
        return HeadsetState(connected = true, kind = kind, hasMic = hasMic, name = name)
    }

    /** Edge detection. Returns the event for a change from [prev] to [next], or null if nothing changed. */
    fun transition(prev: HeadsetState, next: HeadsetState): HeadsetEvent? = when {
        !prev.connected && next.connected -> HeadsetEvent.Connected(next)
        prev.connected && !next.connected -> HeadsetEvent.Disconnected
        else -> null
    }

    private val COMM_PREFERENCE = listOf(
        AudioDeviceInfo.TYPE_WIRED_HEADSET,
        AudioDeviceInfo.TYPE_USB_HEADSET,
        AudioDeviceInfo.TYPE_BLE_HEADSET,
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
    )

    /** Index of the headset to use as the communication device (mic route), or null to keep the default. */
    fun pickCommunicationDevice(devices: List<AudioDev>): Int? {
        for (type in COMM_PREFERENCE) {
            val i = devices.indexOfFirst { it.type == type }
            if (i >= 0) return i
        }
        return null
    }

    /** Short tray text, e.g. "🎧 mic". */
    fun trayLabel(state: HeadsetState): String = when {
        !state.connected -> ""
        state.hasMic -> "🎧 mic"
        else -> "🎧"
    }
}
