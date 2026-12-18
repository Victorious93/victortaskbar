package com.victorious.taskbar.audio

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.provider.Settings

/** Opens the system volume / output panel (Android 10+), or the volume slider on older versions. */
object AudioPanel {
    fun open(context: Context) {
        if (Build.VERSION.SDK_INT >= 29) {
            try {
                context.startActivity(Intent(Settings.Panel.ACTION_VOLUME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (_: Exception) {
                // Some ROMs drop the panel activity; fall through to the volume slider.
            }
        }
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
    }
}
