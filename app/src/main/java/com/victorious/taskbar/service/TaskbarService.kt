package com.victorious.taskbar.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.victorious.taskbar.MainActivity
import com.victorious.taskbar.Permissions
import com.victorious.taskbar.audio.ConnectAction
import com.victorious.taskbar.audio.HeadsetEvent
import com.victorious.taskbar.audio.HeadsetMonitor
import com.victorious.taskbar.data.HeadsetPrefs
import com.victorious.taskbar.data.DockPrefs
import kotlinx.coroutines.flow.first
import com.victorious.taskbar.data.AppEntry
import com.victorious.taskbar.data.AppRepository
import com.victorious.taskbar.data.PinnedAppsStore
import com.victorious.taskbar.ui.StartMenu
import com.victorious.taskbar.ui.EdgeHandle
import com.victorious.taskbar.voice.VoiceActivity
import com.victorious.taskbar.ui.TaskbarBar
import com.victorious.taskbar.theme.FleetThemeClient
import com.victorious.taskbar.theme.TaskbarTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/** Foreground service that draws the bottom taskbar as a system overlay. */
class TaskbarService : LifecycleService(), SavedStateRegistryOwner {

    private val savedStateController = SavedStateRegistryController.create(this)
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    private lateinit var wm: WindowManager
    private var view: ComposeView? = null
    /** Query sent by push-to-talk; the overlay opens the start menu with it, then clears it. */
    private val searchRequest = MutableStateFlow<String?>(null)

    override fun onCreate() {
        savedStateController.performRestore(null)
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        FleetThemeClient.start(this)
        HeadsetMonitor.start(this)
        val headsetPrefs = HeadsetPrefs(this)
        lifecycleScope.launch {
            HeadsetMonitor.events.collect { e ->
                if (e !is HeadsetEvent.Connected) return@collect
                when (val a = headsetPrefs.connectAction.first()) {
                    ConnectAction.None -> Unit
                    ConnectAction.StartMenu -> searchRequest.value = ""
                    is ConnectAction.OpenApp -> AppRepository(this@TaskbarService).launch(a.packageName)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (intent?.action == ACTION_STOP || !Permissions.canDrawOverlays(this)) {
            stopSelf(); return START_NOT_STICKY
        }
        startInForeground()
        if (intent?.action == ACTION_SEARCH) searchRequest.value = intent.getStringExtra(EXTRA_QUERY).orEmpty()
        if (view == null) addOverlay()
        return START_STICKY
    }

    private fun startInForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Taskbar", NotificationManager.IMPORTANCE_MIN))
        }
        val pi = android.app.PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), android.app.PendingIntent.FLAG_IMMUTABLE
        )
        val n: Notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("VictorTaskbar is running")
            .setContentIntent(pi)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop taskbar",
                android.app.PendingIntent.getService(this, 1,
                    Intent(this, TaskbarService::class.java).setAction(ACTION_STOP),
                    android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT))
            .setOngoing(true)
            .build()
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        ServiceCompat.startForeground(this, 1, n, type)
    }

    private fun overlayParams(surface: DockSurface, leftEdge: Boolean) = WindowManager.LayoutParams(
        if (surface.fullWidth) WindowManager.LayoutParams.MATCH_PARENT else WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
        (if (surface.focusable) 0 else WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE) or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = if (surface.fullWidth) Gravity.BOTTOM or Gravity.START
        else Gravity.CENTER_VERTICAL or (if (leftEdge) Gravity.LEFT else Gravity.RIGHT)
    }

    private fun addOverlay() {
        val repo = AppRepository(this)
        val store = PinnedAppsStore(this)
        val dockPrefs = DockPrefs.get(this)
        val initial = dockPrefs.options.value
        val v = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@TaskbarService)
            setViewTreeSavedStateRegistryOwner(this@TaskbarService)
        }
        v.setContent { TaskbarTheme {
            val options by dockPrefs.options.collectAsState()
            var surface by remember { mutableStateOf(DockPolicy.initial(initial.keepExpanded)) }
            var previousKeepExpanded by remember { mutableStateOf(initial.keepExpanded) }
            var startQuery by remember { mutableStateOf("") }
            var touchingBar by remember { mutableStateOf(false) }
            fun transition(event: DockEvent) {
                surface = DockPolicy.next(surface, event, options.keepExpanded)
            }
            val request by searchRequest.collectAsState()
            LaunchedEffect(request) {
                val q = request ?: return@LaunchedEffect
                startQuery = q
                transition(DockEvent.OPEN_MENU)
                searchRequest.value = null
            }
            LaunchedEffect(options.keepExpanded) {
                if (previousKeepExpanded != options.keepExpanded) {
                    previousKeepExpanded = options.keepExpanded
                    surface = DockPolicy.initial(options.keepExpanded)
                }
            }
            val menuOpen = surface == DockSurface.MENU
            var allApps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
            var recent by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
            var launcherAvailable by remember { mutableStateOf(false) }
            val pinnedPkgs by store.pinned.collectAsState(initial = emptyList())
            val pinned = remember(pinnedPkgs) { pinnedPkgs.mapNotNull { repo.entryFor(it) } }
            LaunchedEffect(surface) {
                if (surface != DockSurface.BAR) touchingBar = false
                if (surface == DockSurface.HANDLE) return@LaunchedEffect
                launcherAvailable = FleetHandoff.hasLauncher(this@TaskbarService)
                while (true) {
                    recent = withContext(Dispatchers.IO) { runCatching { repo.recentApps() }.getOrDefault(emptyList()) }
                    delay(10_000)
                }
            }
            LaunchedEffect(menuOpen) {
                if (!menuOpen) startQuery = ""
                if (menuOpen) allApps = withContext(Dispatchers.IO) { repo.launchableApps() }
            }
            LaunchedEffect(surface, options.leftEdge) {
                if (v.isAttachedToWindow) {
                    runCatching { wm.updateViewLayout(v, overlayParams(surface, options.leftEdge)) }
                        .onFailure { stopSelf() }
                }
            }
            LaunchedEffect(surface, options.keepExpanded, touchingBar) {
                if (surface == DockSurface.BAR && !options.keepExpanded && !touchingBar) {
                    delay(DockPolicy.IDLE_MS)
                    transition(DockEvent.IDLE)
                }
            }
            val launch: (String) -> Unit = { packageName ->
                transition(if (packageName == FleetEntryPoints.LAUNCHER_PACKAGE) DockEvent.HANDOFF else DockEvent.LAUNCH_APP)
                runCatching { repo.launch(packageName) }
            }
            val askAssistant: () -> Unit = {
                transition(DockEvent.HANDOFF)
                FleetHandoff.assistant(this@TaskbarService)
            }
            val openLauncher: () -> Unit = {
                transition(DockEvent.HANDOFF)
                FleetHandoff.launcher(this@TaskbarService)
            }
            if (surface == DockSurface.HANDLE) {
                EdgeHandle(leftEdge = options.leftEdge, onExpand = { transition(DockEvent.EXPAND) }, onAssistant = askAssistant)
            } else Column {
                if (menuOpen) StartMenu(
                    apps = allApps,
                    initialQuery = startQuery,
                    pinned = pinnedPkgs.toSet(),
                    onLaunch = launch,
                    onTogglePin = { pkg ->
                        lifecycleScope.launch { if (pkg in pinnedPkgs) store.unpin(pkg) else store.pin(pkg) }
                    },
                    onOpenSettings = {
                        transition(DockEvent.HANDOFF)
                        startActivity(Intent(this@TaskbarService, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    },
                    onAssistant = askAssistant,
                    onOpenLauncher = if (launcherAvailable) openLauncher else null,
                )
                TaskbarBar(pinned, recent,
                    onStart = { transition(if (menuOpen) DockEvent.CLOSE_MENU else DockEvent.OPEN_MENU) },
                    onLaunch = launch,
                    onCollapse = { transition(DockEvent.COLLAPSE) },
                    onAssistant = askAssistant,
                    onVoice = {
                        transition(DockEvent.HANDOFF)
                        startActivity(Intent(this@TaskbarService, VoiceActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    },
                    onTouchActive = { touchingBar = it },
                    onOpenLauncher = if (launcherAvailable) openLauncher else null,
                )
            }
        } }
        wm.addView(v, overlayParams(DockPolicy.initial(initial.keepExpanded), initial.leftEdge))
        view = v
    }

    override fun onDestroy() {
        view?.let { runCatching { wm.removeView(it) } }
        view = null
        HeadsetMonitor.stop()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL = "taskbar"
        const val ACTION_STOP = "com.victorious.taskbar.STOP"
        const val ACTION_SEARCH = "com.victorious.taskbar.SEARCH"
        const val EXTRA_QUERY = "query"
        fun start(ctx: Context) =
            androidx.core.content.ContextCompat.startForegroundService(ctx, Intent(ctx, TaskbarService::class.java))
        fun stop(ctx: Context) = ctx.stopService(Intent(ctx, TaskbarService::class.java))
    }
}
