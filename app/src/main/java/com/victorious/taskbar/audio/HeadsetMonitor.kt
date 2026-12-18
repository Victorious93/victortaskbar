package com.victorious.taskbar.audio

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Watches wired, USB and Bluetooth headsets through AudioManager's device callback (API 23+).
 * Needs no permission. The first callback after [start] sets the baseline and emits no event,
 * so a headset that was already plugged in does not count as "just connected".
 */
object HeadsetMonitor {
    private val _state = MutableStateFlow(HeadsetState.NONE)
    val state: StateFlow<HeadsetState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<HeadsetEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<HeadsetEvent> = _events.asSharedFlow()

    private var audio: AudioManager? = null
    private var users = 0
    private var primed = false

    private val callback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) = refresh()
        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) = refresh()
    }

    @Synchronized
    fun start(context: Context) {
        users++
        if (audio != null) return
        val am = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audio = am
        primed = false
        am.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
        refresh()
    }

    @Synchronized
    fun stop() {
        if (users > 0) users--
        if (users > 0) return
        audio?.unregisterAudioDeviceCallback(callback)
        audio = null
        _state.value = HeadsetState.NONE
    }

    /** Current headset devices, as AudioDeviceInfo, for routing the mic. */
    fun currentDevices(context: Context): List<AudioDeviceInfo> {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        return am.getDevices(AudioManager.GET_DEVICES_ALL).toList()
    }

    private fun refresh() {
        val am = audio ?: return
        val devs = am.getDevices(AudioManager.GET_DEVICES_ALL).map {
            AudioDev(it.type, it.isSource, it.isSink, it.productName?.toString().orEmpty())
        }
        val next = HeadsetClassifier.classify(devs)
        val prev = _state.value
        _state.value = next
        if (!primed) { primed = true; return }
        HeadsetClassifier.transition(prev, next)?.let { _events.tryEmit(it) }
    }
}
