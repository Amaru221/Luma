package com.floatingisland.app.ui.demo

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import com.floatingisland.app.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.floatingisland.app.FloatingIslandApp
import com.floatingisland.app.data.OverlayEngine
import com.floatingisland.app.demo.DemoState
import com.floatingisland.app.data.AppDrawerRepository
import com.floatingisland.app.events.AppGraph
import com.floatingisland.app.events.QuickActions
import com.floatingisland.app.overlay.OverlayState
import com.floatingisland.app.ui.island.IslandCallbacks
import com.floatingisland.app.ui.island.IslandStage
import com.floatingisland.app.ui.island.IslandStageController
import com.floatingisland.app.ui.settings.IslandSettingsSheet
import com.floatingisland.app.ui.theme.IslandColors
import com.floatingisland.app.ui.theme.LocalIslandSettings
import com.floatingisland.core.machine.IslandIntent
import com.floatingisland.core.machine.IslandState
import com.floatingisland.core.model.AlertIcon
import com.floatingisland.core.model.AppDrawer
import com.floatingisland.core.model.AppDrawerItem
import com.floatingisland.core.model.AppDrawerTool
import com.floatingisland.core.model.IslandAlert
import com.floatingisland.core.motion.IslandDimens
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * The interactive showcase: an imagined phone home screen (wallpaper + status bar + home indicator) hosting
 * the live island at the top and a frosted control deck at the bottom with the Demo and Lab tabs.
 */
@Composable
fun DemoScreen(modifier: Modifier = Modifier, onBack: (() -> Unit)? = null) {
    val scope = rememberCoroutineScope()
    val deck = remember { DemoState(scope) }
    val state by deck.coordinator.state.collectAsState()

    val controller = remember {
        IslandStageController(
            initialCompactWidthDp = IslandDimens.compactWidth(deck.music),
            initialExpandedHeightDp = IslandDimens.expandedHeight(deck.music),
            initialVisible = false,
        )
    }

    val context = LocalContext.current
    val graph = remember(context) { (context.applicationContext as FloatingIslandApp).graph }
    val settings by graph.settings.collectAsState()
    var showSettings by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    var resumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    val overlayRunning by OverlayState.running.collectAsState()
    val accessibilityRunning by OverlayState.accessibilityRunning.collectAsState()
    val accessibilityOverlayEnabled by OverlayState.accessibilityOverlayEnabled.collectAsState()
    val useAccessibility = settings.overlayEngine != OverlayEngine.System &&
        (accessibilityRunning || OverlayState.isAccessibilityEnabled(context))
    val accessibilityActive = useAccessibility && accessibilityRunning && accessibilityOverlayEnabled
    val overlayActive = overlayRunning || accessibilityActive
    var awaitingOverlayPermission by remember { mutableStateOf(false) }
    var awaitingAccessibilityEnable by remember { mutableStateOf(false) }

    // When the user comes back from a settings screen, start the overlay automatically. Also pauses
    // the demo ticker and the animated wallpaper while the activity is not resumed.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    resumed = true
                    if (awaitingOverlayPermission) {
                        awaitingOverlayPermission = false
                        if (Settings.canDrawOverlays(context)) OverlayState.start(context)
                    }
                    if (awaitingAccessibilityEnable) {
                        awaitingAccessibilityEnable = false
                        if (OverlayState.isAccessibilityEnabled(context)) OverlayState.start(context)
                    }
                }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> resumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Opening reveal: let the wallpaper breathe for a beat, then pop the music pill in.
    LaunchedEffect(Unit) {
        delay(650)
        deck.coordinator.send(IslandIntent.Focus(deck.music))
    }

    // Simulated live data (music position, recording clock, timer, charging stats). Paused while the
    // activity is not resumed so it never wakes the process in the background.
    LaunchedEffect(resumed) {
        if (!resumed) return@LaunchedEffect
        while (isActive) {
            delay(1_000)
            deck.onTick()
        }
    }

    LaunchedEffect(deck.slowMotion, settings.animationSpeed) {
        controller.motionSpeed = ((if (deck.slowMotion) 0.35f else 1f) * settings.animationSpeed).coerceIn(0.2f, 2f)
    }
    LaunchedEffect(deck.autoCollapse, settings.autoCollapseEnabled, settings.autoCollapseSeconds) {
        val on = deck.autoCollapse || settings.autoCollapseEnabled
        deck.coordinator.autoCollapseEnabled = on
        deck.coordinator.autoCollapseMsOverride = if (on) settings.autoCollapseMs else 0L
    }
    // N12: the Volume chip/card mirrors the real system media volume (and its controls drive it).
    LaunchedEffect(graph) {
        graph.volume.collect { item -> deck.syncVolume(item) }
    }
    // Weather app sync: the Idle weather card mirrors the phone weather app's notification.
    LaunchedEffect(graph) {
        graph.weather.collect { reading -> if (reading != null) deck.syncWeather(reading) }
    }

    val callbacks = remember(deck, graph, context) {
        IslandCallbacks(
            onTogglePlay = { deck.updateMusic { it.copy(isPlaying = !it.isPlaying) } },
            onSeek = { fraction ->
                deck.updateMusic { item ->
                    item.copy(positionMs = (fraction.coerceIn(0f, 1f) * item.durationMs).toLong())
                }
            },
            onSkipNext = {
                deck.updateMusic { item ->
                    if (item.durationMs > 0L) item.copy(positionMs = (item.positionMs + 30_000L) % item.durationMs) else item
                }
            },
            onSkipPrevious = {
                deck.updateMusic { item ->
                    item.copy(positionMs = (item.positionMs - 15_000L).coerceAtLeast(0L))
                }
            },
            onShuffleToggle = { deck.updateMusic { it.copy(isShuffled = !it.isShuffled) } },
            onRepeatToggle = { deck.updateMusic { it.copy(repeatMode = (it.repeatMode + 1) % 3) } },
            onBrightness = { fraction ->
                deck.updateFlashlight { it.copy(brightness = fraction.coerceIn(0.05f, 1f)) }
            },
            onPowerToggle = {
                val next = !deck.flashlight.isOn
                deck.updateFlashlight { it.copy(isOn = next) }
                if (!next) {
                    // If the flashlight card was opened from the app drawer, turning it off closes the
                    // tool and returns to the open drawer (same as the real overlay's TorchChanged off).
                    val s = deck.coordinator.state.value
                    val drawerWaiting = s is IslandState.Expanded && s.queue.any { it is AppDrawerItem }
                    if (drawerWaiting) deck.coordinator.send(IslandIntent.Remove(deck.flashlight.key))
                }
            },
            onNotificationReply = {
                scope.launch {
                    delay(900)
                    deck.coordinator.send(IslandIntent.DismissActive)
                }
            },
            onNotificationRead = { deck.coordinator.send(IslandIntent.DismissActive) },
            onToggleRecording = { deck.updateRecording { it.copy(isPaused = !it.isPaused) } },
            onStopRecording = { deck.coordinator.send(IslandIntent.Remove(deck.recording.key)) },
            onToggleStopwatch = { deck.updateStopwatch { it.copy(isRunning = !it.isRunning) } },
            onResetStopwatch = { deck.updateStopwatch { it.copy(elapsedMs = 0L, isRunning = false) } },
            onToggleTimer = { deck.updateTimer { it.copy(isRunning = !it.isRunning) } },
            onResetTimer = { deck.updateTimer { it.copy(remainingMs = it.totalMs, isRunning = false) } },
            onDismissCard = { deck.coordinator.send(IslandIntent.DismissActive) },
            onLongPress = {
                val entries = AppDrawerRepository.entriesForSelection(context, graph.settings.value.normalizedAppDrawerEntries)
                val drawer = AppDrawerItem(entries = entries)
                deck.appDrawer = drawer
                val wasExpanded = deck.coordinator.state.value is IslandState.Expanded
                deck.coordinator.send(IslandIntent.FocusKeeping(drawer))
                if (!wasExpanded) deck.coordinator.send(IslandIntent.Tap)
            },
            onDrawerEntry = { id ->
                when {
                    id == AppDrawer.toolId(AppDrawerTool.Flashlight) -> {
                        deck.updateFlashlight { it.copy(isOn = true) }
                        deck.coordinator.send(IslandIntent.FocusKeeping(deck.flashlight))
                    }
                    id == AppDrawer.toolId(AppDrawerTool.Recorder) -> {
                        deck.updateRecording { it.copy(isPaused = false) }
                        deck.coordinator.send(IslandIntent.FocusKeeping(deck.recording))
                    }
                    id == AppDrawer.toolId(AppDrawerTool.Stopwatch) -> {
                        deck.updateStopwatch { it.copy(isRunning = true) }
                        deck.coordinator.send(IslandIntent.FocusKeeping(deck.stopwatch))
                    }
                    id.startsWith(AppDrawer.APP_PREFIX) -> {
                        val packageName = id.removePrefix(AppDrawer.APP_PREFIX)
                        val ok = AppDrawerRepository.launchApp(context, packageName)
                        deck.coordinator.send(IslandIntent.DismissActive)
                        if (!ok) {
                            deck.coordinator.send(
                                IslandIntent.Pulse(
                                    IslandAlert("No se pudo abrir la app", AlertIcon.Info, 0xFF9AD7FF, 1_800L)
                                )
                            )
                        }
                    }
                }
            },
            onQuickAction = { id ->
                deck.updateControls { item ->
                    val toggles = if (id in item.activeToggles) item.activeToggles - id else item.activeToggles + id
                    item.copy(activeToggles = toggles)
                }
                if (graph.settings.value.systemPanelsEnabled) {
                    QuickActions.handle(context, graph, id)
                }
            },
            onVolumeChange = { fraction -> graph.setVolumeLevel(fraction) },
            onVolumeMuteToggle = { graph.toggleVolumeMute() },
            onTransferTogglePause = { deck.updateTransfer { it.copy(paused = !it.paused) } },
            onTransferCancel = { deck.coordinator.send(IslandIntent.Remove(deck.transfer.key)) },
            onNoteToggle = { index ->
                deck.updateNotes { item ->
                    item.copy(
                        entries = item.entries.mapIndexed { i, entry ->
                            if (i == index) entry.copy(done = !entry.done) else entry
                        }
                    )
                }
            },
            onAppLaunch = { id ->
                val label = deck.appSearch.shortcuts.firstOrNull { it.id == id }?.label ?: "App"
                val ok = QuickActions.launchShortcut(context, id)
                deck.coordinator.send(
                    IslandIntent.Pulse(
                        IslandAlert(
                            title = if (ok) "Opening $label…" else "No $label app found",
                            icon = if (ok) AlertIcon.Check else AlertIcon.Info,
                            accent = if (ok) 0xFFA9E8C6 else 0xFF9AD7FF,
                            holdMs = 1_500L,
                        )
                    )
                )
            },
            onOpenWeather = {
                if (!graph.openWeatherApp()) {
                    deck.coordinator.send(
                        IslandIntent.Pulse(IslandAlert("No weather app found", AlertIcon.Info, 0xFF9AD7FF, 1_800L))
                    )
                }
            },
        )
    }

    val screenWidthDp = LocalConfiguration.current.screenWidthDp.toFloat()
    var dockHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val hudBottomPadding = with(density) { dockHeightPx.toDp() } + 24.dp + 10.dp

    Box(modifier.fillMaxSize().background(Color(0xFF0A0912))) {
        ApricotDuskWallpaper(Modifier.matchParentSize(), animated = resumed)

        MockStatusBar(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(start = 26.dp, end = 22.dp, top = 12.dp)
                .height(34.dp),
        )

        CompositionLocalProvider(LocalIslandSettings provides settings) {
            IslandStage(
                state = state,
                controller = controller,
                screenWidthDp = screenWidthDp,
                onIntent = { deck.coordinator.send(it) },
                modifier = Modifier.fillMaxSize(),
                topMarginDp = settings.normalizedTopOffsetDp,
                interactive = !controller.scrubbing,
                callbacks = callbacks,
                hapticsEnabled = settings.hapticsEnabled,
            )
        }

        if (deck.debugHud) {
            IslandDebugHud(
                state = state,
                controller = controller,
                screenWidthDp = screenWidthDp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 14.dp, bottom = hudBottomPadding),
            )
        }

        DemoDock(
            deck = deck,
            state = state,
            controller = controller,
            overlayRunning = overlayActive,
            onOverlayClick = {
                when {
                    overlayActive -> OverlayState.stop(context)
                    useAccessibility -> OverlayState.start(context)
                    // Explicit "System overlay" engine: foreground service + Draw over other apps. Android
                    // always draws this window type below the status bar, so it is opt-in only.
                    settings.overlayEngine == OverlayEngine.System -> {
                        if (Settings.canDrawOverlays(context)) {
                            OverlayState.start(context)
                        } else {
                            awaitingOverlayPermission = true
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}"),
                            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                            context.startActivity(intent)
                        }
                    }
                    // Auto (and Accessibility without the service enabled): the accessibility overlay is
                    // the only backend that can draw above the status bar, so guide the user to enable it.
                    else -> {
                        awaitingAccessibilityEnable = true
                        OverlayState.openAccessibilitySettings(context)
                    }
                }
            },
            onOpenSettings = { showSettings = true },
            onBack = onBack,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 14.dp)
                .padding(bottom = 24.dp)
                .onSizeChanged { dockHeightPx = it.height },
        )

        // Home indicator
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
                .size(width = 128.dp, height = 4.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.52f)),
        )

        if (showSettings) {
            IslandSettingsSheet(
                settings = settings,
                onUpdate = { transform -> graph.updateSettings(transform) },
                onDismiss = { showSettings = false },
            )
        }
    }
}

@Composable
private fun MockStatusBar(modifier: Modifier = Modifier) {
    val ink = Color(0xFF2B1B36)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
    ) {
        Text(
            text = "9:41",
            style = TextStyle(color = ink, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.1.sp),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.SignalCellularAlt, contentDescription = null, tint = ink, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
            Icon(Icons.Rounded.Wifi, contentDescription = null, tint = ink, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
            Icon(Icons.Rounded.BatteryFull, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
        }
    }
}
