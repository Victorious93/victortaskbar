package com.victorious.taskbar

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.victorious.taskbar.audio.ConnectAction
import com.victorious.taskbar.data.AppEntry
import com.victorious.taskbar.data.AppRepository
import com.victorious.taskbar.data.HeadsetPrefs
import com.victorious.taskbar.data.DockPrefs
import com.victorious.taskbar.service.FleetHandoff
import com.victorious.taskbar.service.TaskbarService
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.victorious.taskbar.ui.NeonCyan
import com.victorious.taskbar.ui.NeonMagenta
import com.victorious.taskbar.ui.Muted
import com.victorious.taskbar.ui.OnBar
import com.victorious.taskbar.theme.FleetThemeClient
import com.victorious.taskbar.theme.TaskbarTheme
import com.victorious.taskbar.theme.ThemeSource

class MainActivity : ComponentActivity() {
    private val notifPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}
    private var micOk by mutableStateOf(false)
    private val micPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { micOk = it }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FleetThemeClient.start(this)
        setContent { TaskbarTheme { Home() } }
    }

    @Composable
    private fun Home() {
        var overlayOk by remember { mutableStateOf(Permissions.canDrawOverlays(this)) }
        var usageOk by remember { mutableStateOf(Permissions.hasUsageAccess(this)) }
        val owner = LocalLifecycleOwner.current
        DisposableEffect(owner) {
            val obs = LifecycleEventObserver { _, e ->
                if (e == Lifecycle.Event.ON_RESUME) {
                    FleetThemeClient.refresh(this@MainActivity)
                    overlayOk = Permissions.canDrawOverlays(this@MainActivity)
                    usageOk = Permissions.hasUsageAccess(this@MainActivity)
                    micOk = Permissions.hasMicAccess(this@MainActivity)
                }
            }
            owner.lifecycle.addObserver(obs)
            onDispose { owner.lifecycle.removeObserver(obs) }
        }
        Column(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("VictorTaskbar", color = NeonCyan, fontSize = 28.sp)
            val theme by FleetThemeClient.state.collectAsState()
            Text(
                if (theme.source == ThemeSource.FLEET) "Theme: fleet (${theme.mode ?: "?"}) from VictorLaunch"
                else "Theme: built-in neon — ${theme.fallbackReason ?: "fleet theme unavailable"}",
                color = Muted,
            )
            val installMode = remember { InstallInfo.detect(this@MainActivity) }
            Text(
                "Install: ${installMode.label}" +
                    if (installMode == InstallMode.PRIVILEGED) " — usage access granted by the system" else "",
                color = Muted,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(enabled = overlayOk, onClick = {
                    if (Build.VERSION.SDK_INT >= 33) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    TaskbarService.start(this@MainActivity)
                }) { Text("Start taskbar") }
                OutlinedButton(onClick = { TaskbarService.stop(this@MainActivity) }) { Text("Stop") }
            }
            DockDisplayCard()
            ConsentCard(
                title = "Display over other apps (required)",
                body = "Required for the edge handle and dock. VictorTaskbar does not read your screen or what you type.",
                granted = overlayOk,
                button = "Open overlay settings",
            ) { startActivity(Permissions.overlaySettingsIntent(this@MainActivity)) }
            ConsentCard(
                title = "Recent apps (optional)",
                body = "Shows apps opened in the last 24 hours. This stays on your device. Skip for pinned apps only.",
                granted = usageOk,
                button = "Open usage access settings",
            ) { startActivity(Permissions.usageSettingsIntent()) }
            ConsentCard(
                title = "Microphone (optional)",
                body = "Push-to-talk listens only in its visible window. Your speech recognizer may send audio to its provider; VictorTaskbar does not keep recordings. It is not required for Victor Assistant.",
                granted = micOk,
                button = "Allow microphone",
            ) { micPermission.launch(Manifest.permission.RECORD_AUDIO) }
            HeadsetConnectCard()
            Text("Tip: tap the edge handle to expand; long-press it for Victor Assistant. Press ⌄ to collapse the dock at any time.", color = Muted)
        }
    }

    @Composable
    private fun DockDisplayCard() {
        val prefs = remember { DockPrefs.get(this@MainActivity) }
        val options by prefs.options.collectAsState()
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Dock display", color = OnBar, fontSize = 20.sp)
                Text("The compact edge handle keeps the screen free. Expand it when needed; the dock hides after eight seconds or an app launch.", color = Muted)
                Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text("Keep dock expanded", color = OnBar, modifier = Modifier.weight(1f))
                    Switch(checked = options.keepExpanded, onCheckedChange = prefs::setKeepExpanded)
                }
                Text("Handle position", color = Muted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = options.leftEdge, onClick = { prefs.setLeftEdge(true) }, label = { Text("Left") })
                    FilterChip(selected = !options.leftEdge, onClick = { prefs.setLeftEdge(false) }, label = { Text("Right") })
                }
                Text("Victor Assistant uses DroidCommand-AI's on-device panel. No prompt or screen context is sent automatically.", color = Muted)
                TextButton(onClick = { FleetHandoff.assistant(this@MainActivity) }) { Text("Open Victor Assistant") }
            }
        }
    }

    /** "When a headset connects": nothing (default), open the start menu, or open one app. */
    @Composable
    private fun HeadsetConnectCard() {
        val prefs = remember { HeadsetPrefs(this) }
        val action by prefs.connectAction.collectAsState(initial = ConnectAction.None)
        var picking by remember { mutableStateOf(false) }
        var apps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
        fun save(a: ConnectAction) { lifecycleScope.launch { prefs.setConnectAction(a) } }
        LaunchedEffect(action) {
            if (action is ConnectAction.OpenApp && apps.isEmpty()) {
                apps = withContext(Dispatchers.Default) { AppRepository(this@MainActivity).launchableApps() }
            }
        }
        val appLabel = (action as? ConnectAction.OpenApp)?.let { a ->
            apps.firstOrNull { it.packageName == a.packageName }?.label ?: a.packageName
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("When a headset connects", color = OnBar, fontSize = 18.sp)
                Text(
                    "Runs only while the taskbar is running. A headset that is already plugged in when the " +
                        "taskbar starts does not count.",
                    color = Muted,
                )
                Option("Do nothing", action == ConnectAction.None) { save(ConnectAction.None) }
                Option("Open the start menu", action == ConnectAction.StartMenu) { save(ConnectAction.StartMenu) }
                Option(
                    if (appLabel != null) "Open $appLabel" else "Open an app…",
                    action is ConnectAction.OpenApp,
                ) { picking = true }
            }
        }
        if (picking) {
            LaunchedEffect(Unit) {
                if (apps.isEmpty()) apps = withContext(Dispatchers.Default) { AppRepository(this@MainActivity).launchableApps() }
            }
            AlertDialog(
                onDismissRequest = { picking = false },
                confirmButton = { TextButton(onClick = { picking = false }) { Text("Cancel") } },
                title = { Text("Open which app?") },
                text = {
                    LazyColumn(Modifier.heightIn(max = 400.dp)) {
                        items(apps, key = { it.packageName }) { app ->
                            Text(
                                app.label,
                                color = OnBar,
                                modifier = Modifier.fillMaxWidth()
                                    .clickable { save(ConnectAction.OpenApp(app.packageName)); picking = false }
                                    .padding(vertical = 10.dp),
                            )
                        }
                    }
                },
            )
        }
    }

    @Composable
    private fun Option(label: String, selected: Boolean, onClick: () -> Unit) {
        Row(
            Modifier.fillMaxWidth().selectable(selected = selected, onClick = onClick).padding(vertical = 4.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            RadioButton(selected = selected, onClick = onClick)
            Text(label, color = if (selected) NeonCyan else OnBar)
        }
    }

    @Composable
    private fun ConsentCard(title: String, body: String, granted: Boolean, button: String, onClick: () -> Unit) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(title, color = OnBar, fontSize = 18.sp)
                Text(body, color = Muted)
                if (granted) Text("✓ Granted", color = NeonCyan)
                else Button(onClick = onClick) { Text(button) }
            }
        }
    }
}
