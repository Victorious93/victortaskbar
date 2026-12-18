package com.victorious.taskbar.audio

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build

/**
 * Points voice capture at the headset mic for the length of one push-to-talk session.
 * Android 12+: setCommunicationDevice. Older: Bluetooth SCO (a wired headset mic is already
 * the default input once plugged in). Always call [Route.release] when done.
 */
object HeadsetMic {
    class Route(val label: String, val needsWarmup: Boolean, private val undo: () -> Unit) {
        private var released = false
        fun release() { if (!released) { released = true; runCatching(undo) } }
    }

    fun route(context: Context): Route? = runCatching {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (Build.VERSION.SDK_INT >= 31) {
            val devs = am.availableCommunicationDevices
            val i = HeadsetClassifier.pickCommunicationDevice(devs.map { AudioDev(it.type, it.isSource, it.isSink) })
                ?: return@runCatching null
            val dev = devs[i]
            if (!am.setCommunicationDevice(dev)) return@runCatching null
            val bt = dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO || dev.type == AudioDeviceInfo.TYPE_BLE_HEADSET
            Route(dev.productName?.toString()?.ifBlank { null } ?: "Headset", needsWarmup = bt) { am.clearCommunicationDevice() }
        } else {
            val hasSco = am.getDevices(AudioManager.GET_DEVICES_ALL).any { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO }
            if (!hasSco || !am.isBluetoothScoAvailableOffCall) return@runCatching null
            @Suppress("DEPRECATION")
            am.startBluetoothSco()
            @Suppress("DEPRECATION")
            am.isBluetoothScoOn = true
            Route("Bluetooth headset", needsWarmup = true) {
                @Suppress("DEPRECATION")
                am.isBluetoothScoOn = false
                @Suppress("DEPRECATION")
                am.stopBluetoothSco()
            }
        }
    }.getOrNull()
}
