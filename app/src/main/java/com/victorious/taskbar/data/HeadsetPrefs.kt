package com.victorious.taskbar.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.victorious.taskbar.audio.ConnectAction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** The "when a headset connects" choice, stored next to the pinned apps. */
class HeadsetPrefs(private val context: Context) {
    private val key = stringPreferencesKey("headset_connect_action")

    val connectAction: Flow<ConnectAction> = context.dataStore.data.map { ConnectAction.decode(it[key]) }

    suspend fun setConnectAction(a: ConnectAction) = context.dataStore.edit { it[key] = ConnectAction.encode(a) }
}
