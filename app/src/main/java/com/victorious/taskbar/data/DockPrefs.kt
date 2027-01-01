package com.victorious.taskbar.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DockOptions(val keepExpanded: Boolean = false, val leftEdge: Boolean = false)

/** Local display preferences only. No screen or foreground activity information is collected. */
class DockPrefs private constructor(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("dock_display", Context.MODE_PRIVATE)
    private val _options = MutableStateFlow(DockOptions(prefs.getBoolean("keep_expanded", false), prefs.getBoolean("left_edge", false)))
    val options = _options.asStateFlow()

    fun setKeepExpanded(value: Boolean) {
        prefs.edit().putBoolean("keep_expanded", value).apply()
        _options.value = _options.value.copy(keepExpanded = value)
    }

    fun setLeftEdge(value: Boolean) {
        prefs.edit().putBoolean("left_edge", value).apply()
        _options.value = _options.value.copy(leftEdge = value)
    }

    companion object {
        @Volatile private var instance: DockPrefs? = null
        fun get(context: Context): DockPrefs = instance ?: synchronized(this) {
            instance ?: DockPrefs(context).also { instance = it }
        }
    }
}
