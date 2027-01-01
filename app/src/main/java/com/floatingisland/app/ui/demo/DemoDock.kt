package com.floatingisland.app.ui.demo

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import com.floatingisland.app.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.floatingisland.app.FloatingIslandApp
import com.floatingisland.app.demo.DemoState
import com.floatingisland.app.events.MediaTest
import com.floatingisland.app.events.ReplyTest
import com.floatingisland.app.events.VolumeKit
import com.floatingisland.app.events.TelegramTest
import com.floatingisland.app.events.SignalTest
import com.floatingisland.app.events.BlueskyTest
import com.floatingisland.app.events.DiscordTest
import com.floatingisland.app.events.FacebookTest
import com.floatingisland.app.events.InstagramTest
import com.floatingisland.app.events.LinkedInTest
import com.floatingisland.app.events.MastodonTest
import com.floatingisland.app.events.PinterestTest
import com.floatingisland.app.events.RedditTest
import com.floatingisland.app.events.ThreadsTest
import com.floatingisland.app.events.TikTokTest
import com.floatingisland.app.events.XTest
import com.floatingisland.app.events.WhatsAppTest
import com.floatingisland.app.events.WeatherTest
import com.floatingisland.app.onboarding.permissionStepActionLabel
import com.floatingisland.app.onboarding.permissionStepDoneSubtitle
import com.floatingisland.app.onboarding.permissionStepIcon
import com.floatingisland.app.onboarding.permissionStepOptionalSubtitle
import com.floatingisland.app.onboarding.permissionStepPendingSubtitle
import com.floatingisland.app.onboarding.permissionStepTitle
import com.floatingisland.app.onboarding.rememberPermissionChecklist
import com.floatingisland.app.ui.island.IslandStageController
import com.floatingisland.app.ui.island.pressScale
import com.floatingisland.app.ui.theme.IslandColors
import com.floatingisland.core.model.CallOrigin
import com.floatingisland.core.machine.DismissTarget
import com.floatingisland.core.machine.IslandIntent
import com.floatingisland.core.machine.IslandState
import com.floatingisland.core.machine.displayItem
import com.floatingisland.core.model.IslandKind
import com.floatingisland.core.motion.IslandMotionTokens
import com.floatingisland.core.motion.SpringTokens
import com.floatingisland.core.motion.overshootFraction
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

/** Frosted dark control deck floating at the bottom of the demo screen. */
@Composable
fun DemoDock(
    deck: DemoState,
    state: IslandState,
    controller: IslandStageController,
    overlayRunning: Boolean,
    onOverlayClick: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(32.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                shadowElevation = 34.dp.toPx()
                this.shape = shape
                clip = false
            }
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xF21E1D30), Color(0xF20A0A15))))
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.17f), Color.White.copy(alpha = 0.04f))),
                shape = shape,
            )
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    val backInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .pressScale(backInteraction, pressedScale = 0.92f)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.07f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                            .clickable(
                                interactionSource = backInteraction,
                                indication = null,
                                role = Role.Button,
                                onClick = onBack,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to home",
                            tint = Color.White.copy(alpha = 0.86f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                }
                SegmentedTabs(
                    tabs = listOf(
                        "Demo" to Icons.Rounded.AutoAwesome,
                        "Lab" to Icons.Rounded.Tune,
                        "Live" to Icons.Rounded.Sensors,
                    ),
                    selected = deck.tab,
                    onSelect = { deck.tab = it },
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                val gearInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .pressScale(gearInteraction, pressedScale = 0.92f)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.07f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                        .clickable(
                            interactionSource = gearInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = onOpenSettings,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Island settings",
                        tint = Color.White.copy(alpha = 0.84f),
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
            AnimatedContent(
                targetState = deck.tab,
                transitionSpec = {
                    (fadeIn(tween(220)) + slideInVertically(tween(260)) { it / 14 }) togetherWith
                        (fadeOut(tween(120)) + slideOutVertically(tween(160)) { -it / 16 })
                },
                label = "dockTabs",
                modifier = Modifier.fillMaxWidth(),
            ) { tab ->
                when (tab) {
                    0 -> DemoControls(deck, state, overlayRunning, onOverlayClick)
                    1 -> LabControls(deck, controller)
                    else -> LiveControls(overlayRunning, onOverlayClick)
                }
            }
        }
    }
}

/** The 14 demoable island options: each chip toggles its item on/off (multi-active, queue-aware). */
private data class DemoOption(val kind: IslandKind, val label: String, val icon: ImageVector)

private val DEMO_OPTIONS = listOf(
    DemoOption(IslandKind.Music, "Music", Icons.Rounded.MusicNote),
    DemoOption(IslandKind.Charging, "Charging", Icons.Rounded.Bolt),
    DemoOption(IslandKind.Flashlight, "Torch", Icons.Rounded.FlashlightOn),
    DemoOption(IslandKind.Notification, "Message", Icons.Rounded.ChatBubble),
    DemoOption(IslandKind.Recording, "Record", Icons.Rounded.FiberManualRecord),
    DemoOption(IslandKind.Timer, "Timer", Icons.Rounded.Timer),
    DemoOption(IslandKind.Controls, "Controls", Icons.Rounded.Tune),
    DemoOption(IslandKind.Volume, "Volume", Icons.Rounded.VolumeUp),
    DemoOption(IslandKind.Transfer, "Transfer", Icons.Rounded.Download),
    DemoOption(IslandKind.Barcode, "Barcode", Icons.Rounded.QrCode2),
    DemoOption(IslandKind.Notes, "Notes", Icons.Rounded.Checklist),
    DemoOption(IslandKind.Navigation, "Nav", Icons.Rounded.TurnRight),
    DemoOption(IslandKind.AppSearch, "Search", Icons.Rounded.Search),
    DemoOption(IslandKind.Idle, "Idle", Icons.Rounded.WbSunny),
)

/** Keys currently active or queued, so the first menu's toggle chips reflect the live island state. */
private fun IslandState.presentOptionKeys(): Set<String> = when (this) {
    IslandState.Hidden -> emptySet()
    is IslandState.Compact -> (listOf(active) + queue).map { it.key }.toSet()
    is IslandState.Expanded -> (listOf(active) + queue).map { it.key }.toSet()
    is IslandState.Alert -> (listOfNotNull(previous) + queue).map { it.key }.toSet()
    is IslandState.Dismissing ->
        if (target == DismissTarget.Hidden) emptySet()
        else (listOfNotNull(active, nextActive) + queue).map { it.key }.toSet()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DemoControls(
    deck: DemoState,
    state: IslandState,
    overlayRunning: Boolean,
    onOverlayClick: () -> Unit,
) {
    val activeKind = state.displayItem?.kind
    val expanded = state is IslandState.Expanded
    val hidden = state is IslandState.Hidden
    val presentKeys = state.presentOptionKeys()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Like the Lab's toggle row: every content option is a checkbox chip with live on/off state.
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            DEMO_OPTIONS.forEach { option ->
                ToggleChip(
                    icon = option.icon,
                    label = option.label,
                    checked = deck.itemFor(option.kind).key in presentKeys,
                    onClick = { deck.toggleOption(option.kind, presentKeys) },
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            val expandLabel = when {
                hidden -> "Show"
                expanded -> "Collapse"
                else -> "Expand"
            }
            val expandIcon = if (expanded) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess
            DockButton(
                icon = expandIcon,
                label = expandLabel,
                onClick = {
                    when {
                        hidden -> deck.focus(activeKind ?: IslandKind.Music)
                        expanded -> deck.coordinator.send(IslandIntent.Collapse)
                        else -> deck.coordinator.send(IslandIntent.Tap)
                    }
                },
                modifier = Modifier.weight(1f),
                style = DockButtonStyle.Primary,
            )
            DockButton(
                icon = Icons.Rounded.Bolt,
                label = "Pulse",
                onClick = { deck.triggerPulse() },
                modifier = Modifier.weight(1f),
                style = DockButtonStyle.Amber,
            )
            DockButton(
                icon = if (hidden) Icons.Rounded.WbSunny else Icons.Rounded.VisibilityOff,
                label = if (hidden) "Idle" else "Hide",
                onClick = {
                    if (hidden) deck.focus(IslandKind.Idle) else deck.coordinator.send(IslandIntent.Hide)
                },
                modifier = Modifier.weight(1f),
                style = DockButtonStyle.Neutral,
            )
        }

        DockButton(
            icon = if (overlayRunning) Icons.Rounded.CheckCircle else Icons.Rounded.Layers,
            label = if (overlayRunning) "Island live over apps · tap to stop" else "Launch floating island over apps",
            onClick = onOverlayClick,
            modifier = Modifier.fillMaxWidth(),
            style = if (overlayRunning) DockButtonStyle.Active else DockButtonStyle.Outline,
        )
    }
}

@Composable
private fun LabControls(deck: DemoState, controller: IslandStageController) {
    val scope = rememberCoroutineScope()
    val scrubbing = controller.scrubbing
    val spring = controller.expandSpring
    val overshoot = overshootFraction(spring.dampingRatio) * 100f

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Scrub mode",
                    style = TextStyle(color = IslandColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                )
                Text(
                    text = if (scrubbing) {
                        String.format(Locale.US, "Frozen at travel %.2f · drag the slider", controller.scrubProgress)
                    } else {
                        "Inspect every frame from compact (0) to expanded (1)"
                    },
                    style = TextStyle(color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp, fontWeight = FontWeight.Medium),
                    maxLines = 1,
                )
            }
            GlassSwitch(
                checked = scrubbing,
                onCheckedChange = { on ->
                    if (on) {
                        controller.scrubProgress = controller.effectiveTravel().coerceIn(0f, 1f)
                        controller.scrubbing = true
                    } else {
                        scope.launch {
                            controller.syncFromScrub(controller.scrubProgress)
                            controller.scrubbing = false
                        }
                    }
                },
            )
        }

        GlassSlider(
            value = controller.scrubProgress,
            onValueChange = { controller.scrubProgress = it },
            valueRange = 0f..1f,
            enabled = scrubbing,
            accent = IslandColors.Mint,
        )

        Spacer(Modifier.height(1.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                LabLabel("Stiffness", "${spring.stiffness.roundToInt()}", valueColor = IslandColors.Violet)
                GlassSlider(
                    value = spring.stiffness,
                    onValueChange = { raw ->
                        val stepped = ((raw / 10f).roundToInt() * 10).toFloat().coerceIn(120f, 800f)
                        controller.expandSpring = SpringTokens(stepped, spring.dampingRatio)
                    },
                    valueRange = 120f..800f,
                    enabled = !scrubbing,
                    accent = IslandColors.Violet,
                )
            }
            Column(Modifier.weight(1f)) {
                LabLabel(
                    text = "Damping",
                    value = "${String.format(Locale.US, "%.2f", spring.dampingRatio)} · ${String.format(Locale.US, "%.1f", overshoot)}% over",
                    valueColor = IslandColors.Amber,
                )
                GlassSlider(
                    value = spring.dampingRatio,
                    onValueChange = { raw ->
                        val stepped = (raw * 100f).roundToInt() / 100f
                        controller.expandSpring = SpringTokens(spring.stiffness, stepped.coerceIn(0.45f, 1f))
                    },
                    valueRange = 0.45f..1f,
                    enabled = !scrubbing,
                    accent = IslandColors.Amber,
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            ToggleChip(Icons.Rounded.Speed, "Slow-mo", deck.slowMotion) { deck.slowMotion = !deck.slowMotion }
            ToggleChip(Icons.Rounded.Tune, "HUD", deck.debugHud) { deck.debugHud = !deck.debugHud }
            ToggleChip(Icons.Rounded.Timer, "Auto-collapse", deck.autoCollapse) { deck.autoCollapse = !deck.autoCollapse }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            DockButton(
                icon = Icons.Rounded.Replay,
                label = "Replay",
                onClick = { deck.replayExpand() },
                modifier = Modifier.weight(1f),
                style = DockButtonStyle.Primary,
                height = 40.dp,
            )
            DockButton(
                icon = Icons.Rounded.PlaylistPlay,
                label = "Queue",
                onClick = { deck.queueDemo() },
                modifier = Modifier.weight(1f),
                style = DockButtonStyle.Outline,
                height = 40.dp,
            )
            DockButton(
                icon = Icons.Rounded.Layers,
                label = "Stack",
                onClick = { deck.stackDemo() },
                modifier = Modifier.weight(1f),
                style = DockButtonStyle.Amber,
                height = 40.dp,
            )
        }
    }
}

private fun callDurationLabel(ms: Long): String {
    val total = (ms / 1000L).coerceAtLeast(0L)
    return String.format(java.util.Locale.US, "%d:%02d", total / 60, total % 60)
}

/** Live status of the real event sources (notification access, media session, torch, notifications). */
@Composable
private fun LiveControls(
    overlayRunning: Boolean,
    onOverlayClick: () -> Unit,
) {
    val context = LocalContext.current
    val graph = remember(context) { (context.applicationContext as FloatingIslandApp).graph }
    val permissions = rememberPermissionChecklist(context)
    val status by graph.status.collectAsState()
    val appSettings by graph.settings.collectAsState()
    val volumeState by graph.volume.collectAsState()
    val weatherReading by graph.weather.collectAsState()
    val weatherOnline by graph.weatherOnline.collectAsState()
    val weather = weatherReading
    var lastWeatherTest by remember { mutableStateOf<String?>(null) }
    var mediaTestRunning by remember { mutableStateOf(MediaTest.isRunning && !MediaTest.isVideoRunning) }
    var videoTestRunning by remember { mutableStateOf(MediaTest.isVideoRunning) }
    LaunchedEffect(Unit) { graph.refreshAccess() }
    val flowRule = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            graph.onTestReplyPosted()
            ReplyTest.post(context)
        }
    }
    val weatherRule = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) lastWeatherTest = WeatherTest.post(context)
    }
    val callRule = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { _ ->
        graph.refreshCallAccess()
    }
    var lastWhatsAppTest by remember { mutableStateOf<String?>(null) }
    var lastTelegramTest by remember { mutableStateOf<String?>(null) }
    var lastSignalTest by remember { mutableStateOf<String?>(null) }
    var lastDiscordTest by remember { mutableStateOf<String?>(null) }
    var lastXTest by remember { mutableStateOf<String?>(null) }
    var lastInstagramTest by remember { mutableStateOf<String?>(null) }
    var socialPosted by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var pendingWhatsAppPost by remember { mutableStateOf<(() -> Unit)?>(null) }
    val waPermissionRule = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) pendingWhatsAppPost?.invoke()
        pendingWhatsAppPost = null
    }
    fun postWhatsApp(action: () -> Unit) {
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            pendingWhatsAppPost = action
            waPermissionRule.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 260.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // N6: checklist shared with the first-run onboarding and Home. Live status for the three key
        // accesses, each with a direct button to its Android settings/permission; refreshes on resume.
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Permisos de Luma",
                    style = TextStyle(color = IslandColors.TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                )
                Text(
                    text = "${permissions.checklist.doneCount} de ${permissions.checklist.requiredCount} listos",
                    style = TextStyle(color = Color.White.copy(alpha = 0.55f), fontSize = 10.5.sp, fontWeight = FontWeight.Medium),
                    maxLines = 1,
                )
            }
        }
        permissions.checklist.items.forEach { item ->
            val step = item.step
            val subtitle = when {
                !item.required -> permissionStepOptionalSubtitle()
                item.done -> permissionStepDoneSubtitle(step)
                else -> permissionStepPendingSubtitle(step)
            }
            LiveSourceRow(
                icon = permissionStepIcon(step),
                title = permissionStepTitle(step),
                subtitle = subtitle,
            ) {
                when {
                    !item.required -> LivePill("N/A", Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.07f))
                    item.done -> LivePill("Listo", IslandColors.MintBright, IslandColors.Mint.copy(alpha = 0.18f))
                    else -> DockButton(
                        icon = permissionStepIcon(step),
                        label = permissionStepActionLabel(step),
                        onClick = { permissions.request(step) },
                        style = DockButtonStyle.Amber,
                        height = 34.dp,
                    )
                }
            }
        }

        // N2: live Do Not Disturb state driving the notification pill rule (calls/charging unaffected).
        LiveSourceRow(
            icon = Icons.Rounded.DoNotDisturbOn,
            title = "No molestar",
            subtitle = when {
                !status.dndActive -> "Inactivo · las píldoras de notificaciones se muestran"
                appSettings.respectDndEnabled -> "Activo · las píldoras de notificaciones no se muestran"
                else -> "Activo · regla desactivada; las notificaciones se muestran"
            },
        ) {
            LivePill(
                text = if (status.dndActive) "On" else "Off",
                content = if (status.dndActive) IslandColors.Amber else Color.White.copy(alpha = 0.6f),
                container = if (status.dndActive) IslandColors.Amber.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.07f),
            )
        }

        LiveSourceRow(
            icon = Icons.Rounded.MusicNote,
            title = "Media session",
            subtitle = when {
                status.mediaTitle != null -> listOfNotNull(status.mediaTitle, status.mediaArtist?.takeIf { it.isNotBlank() }).joinToString(" · ").take(34)
                else -> "No active session"
            },
        ) {
            when {
                status.mediaTitle == null -> LivePill("—", Color.White.copy(alpha = 0.6f), Color.White.copy(alpha = 0.07f))
                status.mediaPlaying -> LivePill("Playing", IslandColors.MintInk, IslandColors.MintBright)
                else -> LivePill("Paused", Color(0xFFFFD38C), IslandColors.Amber.copy(alpha = 0.18f))
            }
        }

        // Real MediaSession helper: a dummy track owned by this app so every music card control can be
        // verified on emulators (play/pause, next/previous, seek, shuffle/repeat) without a player app.
        LiveSourceRow(
            icon = Icons.Rounded.MusicNote,
            title = "Media test",
            subtitle = if (mediaTestRunning) {
                "Test session active · control it from the island over apps"
            } else {
                "Runs a dummy MediaSession to test play/pause, next/prev and seek"
            },
        ) {
            DockButton(
                icon = if (mediaTestRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                label = if (mediaTestRunning) "Stop" else "Start",
                onClick = {
                    if (mediaTestRunning) {
                        MediaTest.stop()
                        mediaTestRunning = false
                    } else if (MediaTest.start(context)) {
                        mediaTestRunning = true
                        videoTestRunning = false
                    }
                },
                style = DockButtonStyle.Outline,
                height = 34.dp,
            )
        }

        // Video-like MediaSession helper (no metadata, BUFFERING→PLAYING, no skip actions): verifies the
        // video path (YouTube/Flow style) on emulators without a video app installed.
        LiveSourceRow(
            icon = Icons.Rounded.MusicNote,
            title = "Video test",
            subtitle = if (videoTestRunning) {
                "Buffering→playing video session active · no metadata, controls via fallback"
            } else {
                "Runs a video-like MediaSession (no metadata, BUFFERING first, skip fallback)"
            },
        ) {
            DockButton(
                icon = if (videoTestRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                label = if (videoTestRunning) "Stop" else "Start",
                onClick = {
                    if (videoTestRunning) {
                        MediaTest.stop()
                        videoTestRunning = false
                    } else if (MediaTest.start(context, asVideo = true)) {
                        videoTestRunning = true
                        mediaTestRunning = false
                    }
                },
                style = DockButtonStyle.Outline,
                height = 34.dp,
            )
        }

        // N12: real system media volume (AudioManager STREAM_MUSIC), also shown as a HUD by the overlay.
        LiveSourceRow(
            icon = if (volumeState.muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
            title = "Media volume",
            subtitle = if (volumeState.muted) {
                "Muted · ${volumeState.outputLabel}"
            } else {
                "${VolumeKit.percentLabel(volumeState.level)} · ${volumeState.outputLabel}"
            },
        ) {
            LivePill(
                text = if (volumeState.muted) "Muted" else VolumeKit.percentLabel(volumeState.level),
                content = if (volumeState.muted) IslandColors.Amber else IslandColors.TextPrimary,
                container = if (volumeState.muted) IslandColors.Amber.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.08f),
            )
        }

        LiveSourceRow(
            icon = Icons.Rounded.WbSunny,
            title = "Tiempo",
            subtitle = weather?.let { w ->
                val method = w.locationSource.takeIf { it.isNotBlank() }
                val source = when (method) {
                    "IP" -> "vía ${w.sourceApp} · IP (aprox.)"
                    "GPS" -> "vía ${w.sourceApp} · GPS"
                    else -> "vía ${w.sourceApp}"
                }
                listOfNotNull(
                    "${w.temperatureC}° ${w.condition}",
                    w.location.takeIf { it.isNotBlank() },
                    source,
                ).joinToString(" · ")
            } ?: when {
                weatherOnline.loading -> "Buscando tiempo por Open-Meteo…"
                weatherOnline.error -> "Sin conexión con Open-Meteo; reintentando…"
                else -> "Esperando la app del tiempo o la consulta a Open-Meteo (IP/GPS)"
            },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (weather != null) {
                    weather.locationSource.takeIf { it.isNotBlank() }?.let { method ->
                        LivePill(
                            text = if (method == "IP") "IP" else "GPS",
                            content = if (method == "IP") IslandColors.Amber else Color(0xFF5BE38F),
                            container = (if (method == "IP") IslandColors.Amber else Color(0xFF5BE38F)).copy(alpha = 0.16f),
                        )
                    }
                    LivePill("${weather.temperatureC}°", IslandColors.TextPrimary, Color.White.copy(alpha = 0.08f))
                }
                DockButton(
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    label = "Open",
                    onClick = { graph.openWeatherApp() },
                    style = DockButtonStyle.Outline,
                    height = 32.dp,
                )
            }
        }

        LiveSourceRow(
            icon = Icons.Rounded.FlashlightOn,
            title = "Flashlight",
            subtitle = when {
                !status.torchAvailable -> "No flash on this device"
                status.torchOn && !status.torchBrightnessSupported -> "On · fixed brightness (no strength levels in this flash HAL)"
                status.torchOn -> "On · brightness ${(status.torchBrightness * 100).toInt()}% · detected by the camera service"
                !status.torchBrightnessSupported -> "Off · fixed brightness (no strength levels in this flash HAL)"
                else -> "Off · brightness control available (${(status.torchBrightness * 100).toInt()}%)"
            },
        ) {
            when {
                !status.torchAvailable -> LivePill("N/A", Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.07f))
                else -> DockButton(
                    icon = if (status.torchOn) Icons.Rounded.FlashlightOff else Icons.Rounded.FlashlightOn,
                    label = if (status.torchOn) "Turn off" else "Turn on",
                    // Real CameraManager torch toggle: shows the Flashlight pill over apps, where its power
                    // button and brightness slider control the same torch.
                    onClick = { graph.toggleTorch() },
                    style = if (status.torchOn) DockButtonStyle.Active else DockButtonStyle.Outline,
                    height = 34.dp,
                )
            }
        }

        LiveSourceRow(
            icon = Icons.Rounded.ChatBubble,
            title = "Notifications seen",
            subtitle = if (status.notificationsSeen == 0) {
                "Post one with adb or any app while the island runs"
            } else {
                "${status.notificationsSeen} received · last ${status.lastNotificationApp ?: "—"}"
            },
        ) {
            LivePill("${status.notificationsSeen}", IslandColors.TextPrimary, Color.White.copy(alpha = 0.08f))
        }

        // Tailscale control: real VPN state (TRANSPORT_VPN owned by com.tailscale.ipn) + automation broadcasts.
        LiveSourceRow(
            icon = if (status.tailscaleConnected) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
            title = "Tailscale",
            subtitle = when {
                !status.tailscaleInstalled -> "Tailscale app not installed"
                status.tailscaleConnected -> "Connected · VPN active (tap Disconnect to turn it off)"
                else -> "Disconnected · tap Connect to turn the VPN on"
            },
        ) {
            when {
                !status.tailscaleInstalled -> LivePill("N/A", Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.07f))
                else -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    DockButton(
                        icon = if (status.tailscaleConnected) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                        label = if (status.tailscaleConnected) "Disconnect" else "Connect",
                        onClick = { graph.toggleTailscale() },
                        style = if (status.tailscaleConnected) DockButtonStyle.Active else DockButtonStyle.Outline,
                        height = 34.dp,
                    )
                    DockButton(
                        icon = Icons.AutoMirrored.Rounded.OpenInNew,
                        label = "Open",
                        onClick = { graph.openTailscale() },
                        style = DockButtonStyle.Outline,
                        height = 34.dp,
                    )
                }
            }
        }

        // Real phone calls: TelephonyCallback onCallStateChanged -> CallItem pill (handset + timer), with
        // answer / hang up / mute in the expanded card. On the emulator: `adb emu gsm call 5551234`.
        LiveSourceRow(
            icon = Icons.Rounded.Call,
            title = "Calls",
            subtitle = when {
                !status.callPermissionGranted -> "Grant phone state + call control to show the call pill"
                status.callRinging -> "Incoming · ${status.callCaller ?: "Unknown"}"
                status.callActive -> "On call · ${status.callCaller ?: "Phone"} · ${callDurationLabel(status.callDurationMs)}"
                else -> "No active call · adb emu gsm call 5551234 to test"
            },
        ) {
            when {
                !status.callPermissionGranted -> DockButton(
                    icon = Icons.Rounded.Call,
                    label = "Grant",
                    onClick = {
                        callRule.launch(
                            arrayOf(
                                Manifest.permission.READ_PHONE_STATE,
                                Manifest.permission.ANSWER_PHONE_CALLS,
                                Manifest.permission.READ_CALL_LOG,
                            )
                        )
                    },
                    style = DockButtonStyle.Amber,
                    height = 34.dp,
                )
                status.callRinging -> LivePill("Ringing", IslandColors.MintInk, IslandColors.MintBright)
                status.callActive -> LivePill(callDurationLabel(status.callDurationMs), IslandColors.MintInk, IslandColors.MintBright)
                else -> LivePill("Idle", Color.White.copy(alpha = 0.6f), Color.White.copy(alpha = 0.07f))
            }
        }

        // WhatsApp message test: posts a MessagingStyle notification tagged as WhatsApp, routed through
        // the real WhatsApp path (green identity, sender/message, inline RemoteInput reply).
        LiveSourceRow(
            icon = Icons.Rounded.ChatBubble,
            title = "Prueba de mensaje de WhatsApp",
            subtitle = when {
                status.lastWhatsAppReply != null -> "Respuesta recibida: \"${status.lastWhatsAppReply}\""
                lastWhatsAppTest != null -> "Publicado: $lastWhatsAppTest \u00b7 abre la isla para responder"
                else -> "Publica una notificación MessagingStyle de WhatsApp con Reply inline"
            },
        ) {
            DockButton(
                icon = Icons.Rounded.Send,
                label = if (status.lastWhatsAppReply == null) "Publicar" else "Otra vez",
                onClick = {
                    postWhatsApp {
                        graph.onWhatsAppTestPosted()
                        lastWhatsAppTest = if (WhatsAppTest.postMessage(context)) "Luc\u00eda" else null
                    }
                },
                style = DockButtonStyle.Outline,
                height = 34.dp,
            )
        }

        // WhatsApp call test: incoming voice/video CallStyle notifications with real Answer / Decline /
        // Hang up / Mute actions delivered through PendingIntents (same path as WhatsApp VoIP calls).
        LiveSourceRow(
            icon = Icons.Rounded.Call,
            title = "Prueba de llamada de WhatsApp",
            subtitle = when {
                status.callOrigin == CallOrigin.WhatsApp && status.callRinging ->
                    "Llamada entrante de ${if (status.callIsVideo) "vídeo" else "voz"} \u00b7 ${status.callCaller ?: "WhatsApp"}"
                status.callOrigin == CallOrigin.WhatsApp && status.callActive ->
                    "En llamada de WhatsApp \u00b7 ${status.callCaller ?: "WhatsApp"} \u00b7 ${callDurationLabel(status.callDurationMs)}"
                else -> "Publica una llamada entrante de WhatsApp y responde / rechaza desde la isla"
            },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                DockButton(
                    icon = Icons.Rounded.Call,
                    label = "Voz",
                    onClick = { postWhatsApp { WhatsAppTest.postCall(context, video = false) } },
                    style = DockButtonStyle.Outline,
                    height = 34.dp,
                )
                DockButton(
                    icon = Icons.Rounded.Videocam,
                    label = "Vídeo",
                    onClick = { postWhatsApp { WhatsAppTest.postCall(context, video = true) } },
                    style = DockButtonStyle.Outline,
                    height = 34.dp,
                )
            }
        }

        // Telegram message test: posts a MessagingStyle notification tagged as Telegram, routed through
        // the real Telegram path (blue identity, sender/message, inline RemoteInput reply).
        LiveSourceRow(
            icon = Icons.Rounded.ChatBubble,
            title = "Prueba de mensaje de Telegram",
            subtitle = when {
                status.lastTelegramReply != null -> "Respuesta recibida: \"${status.lastTelegramReply}\""
                lastTelegramTest != null -> "Publicado: $lastTelegramTest \u00b7 abre la isla para responder"
                else -> "Publica una notificación MessagingStyle de Telegram con Reply inline"
            },
        ) {
            DockButton(
                icon = Icons.Rounded.Send,
                label = if (status.lastTelegramReply == null) "Publicar" else "Otra vez",
                onClick = {
                    postWhatsApp {
                        graph.onTelegramTestPosted()
                        lastTelegramTest = if (TelegramTest.postMessage(context)) "Marta" else null
                    }
                },
                style = DockButtonStyle.Outline,
                height = 34.dp,
            )
        }

        // Telegram call test: incoming voice/video call notifications with real Answer / Decline /
        // Hang up / Mute actions delivered through PendingIntents (same path as Telegram VoIP calls).
        LiveSourceRow(
            icon = Icons.Rounded.Call,
            title = "Prueba de llamada de Telegram",
            subtitle = when {
                status.callOrigin == CallOrigin.Telegram && status.callRinging ->
                    "Llamada entrante de ${if (status.callIsVideo) "vídeo" else "voz"} \u00b7 ${status.callCaller ?: "Telegram"}"
                status.callOrigin == CallOrigin.Telegram && status.callActive ->
                    "En llamada de Telegram \u00b7 ${status.callCaller ?: "Telegram"} \u00b7 ${callDurationLabel(status.callDurationMs)}"
                else -> "Publica una llamada entrante de Telegram y responde / rechaza desde la isla"
            },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                DockButton(
                    icon = Icons.Rounded.Call,
                    label = "Voz",
                    onClick = { postWhatsApp { TelegramTest.postCall(context, video = false) } },
                    style = DockButtonStyle.Outline,
                    height = 34.dp,
                )
                DockButton(
                    icon = Icons.Rounded.Videocam,
                    label = "Vídeo",
                    onClick = { postWhatsApp { TelegramTest.postCall(context, video = true) } },
                    style = DockButtonStyle.Outline,
                    height = 34.dp,
                )
            }
        }

        // Signal message test: rides the real Signal path (blue identity, sender/message, inline reply).
        LiveSourceRow(
            icon = Icons.Rounded.ChatBubble,
            title = "Prueba de mensaje de Signal",
            subtitle = when {
                status.lastSignalReply != null -> "Respuesta recibida: \"${status.lastSignalReply}\""
                lastSignalTest != null -> "Publicado: $lastSignalTest · abre la isla para responder"
                else -> "Publica una notificación MessagingStyle de Signal con Reply inline"
            },
        ) {
            DockButton(
                icon = Icons.Rounded.Send,
                label = if (status.lastSignalReply == null) "Publicar" else "Otra vez",
                onClick = {
                    postWhatsApp {
                        graph.onSignalTestPosted()
                        lastSignalTest = if (SignalTest.postMessage(context)) "Emma" else null
                    }
                },
                style = DockButtonStyle.Outline,
                height = 34.dp,
            )
        }

        // Signal call test: incoming voice/video call with Answer / Decline / Hang up / Mute.
        LiveSourceRow(
            icon = Icons.Rounded.Call,
            title = "Prueba de llamada de Signal",
            subtitle = when {
                status.callOrigin == CallOrigin.Signal && status.callRinging ->
                    "Llamada entrante de ${if (status.callIsVideo) "vídeo" else "voz"} · ${status.callCaller ?: "Signal"}"
                status.callOrigin == CallOrigin.Signal && status.callActive ->
                    "En llamada de Signal · ${status.callCaller ?: "Signal"} · ${callDurationLabel(status.callDurationMs)}"
                else -> "Publica una llamada entrante de Signal y responde / rechaza desde la isla"
            },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                DockButton(
                    icon = Icons.Rounded.Call,
                    label = "Voz",
                    onClick = { postWhatsApp { SignalTest.postCall(context, video = false) } },
                    style = DockButtonStyle.Outline,
                    height = 34.dp,
                )
                DockButton(
                    icon = Icons.Rounded.Videocam,
                    label = "Vídeo",
                    onClick = { postWhatsApp { SignalTest.postCall(context, video = true) } },
                    style = DockButtonStyle.Outline,
                    height = 34.dp,
                )
            }
        }

        // Discord message test: rides the real Discord path (blurple identity, sender/message, inline reply).
        LiveSourceRow(
            icon = Icons.Rounded.ChatBubble,
            title = "Prueba de mensaje de Discord",
            subtitle = when {
                status.lastDiscordReply != null -> "Respuesta recibida: \"${status.lastDiscordReply}\""
                lastDiscordTest != null -> "Publicado: $lastDiscordTest · abre la isla para responder"
                else -> "Publica una notificación de mensaje directo de Discord con Reply inline"
            },
        ) {
            DockButton(
                icon = Icons.Rounded.Send,
                label = if (status.lastDiscordReply == null) "Publicar" else "Otra vez",
                onClick = {
                    postWhatsApp {
                        graph.onDiscordTestPosted()
                        lastDiscordTest = if (DiscordTest.postMessage(context)) "Alex" else null
                    }
                },
                style = DockButtonStyle.Outline,
                height = 34.dp,
            )
        }

        // Discord call test: incoming voice/video call with Answer / Decline / Hang up / Mute.
        LiveSourceRow(
            icon = Icons.Rounded.Call,
            title = "Prueba de llamada de Discord",
            subtitle = when {
                status.callOrigin == CallOrigin.Discord && status.callRinging ->
                    "Llamada entrante de ${if (status.callIsVideo) "vídeo" else "voz"} · ${status.callCaller ?: "Discord"}"
                status.callOrigin == CallOrigin.Discord && status.callActive ->
                    "En llamada de Discord · ${status.callCaller ?: "Discord"} · ${callDurationLabel(status.callDurationMs)}"
                else -> "Publica una llamada entrante de Discord y responde / rechaza desde la isla"
            },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                DockButton(
                    icon = Icons.Rounded.Call,
                    label = "Voz",
                    onClick = { postWhatsApp { DiscordTest.postCall(context, video = false) } },
                    style = DockButtonStyle.Outline,
                    height = 34.dp,
                )
                DockButton(
                    icon = Icons.Rounded.Videocam,
                    label = "Vídeo",
                    onClick = { postWhatsApp { DiscordTest.postCall(context, video = true) } },
                    style = DockButtonStyle.Outline,
                    height = 34.dp,
                )
            }
        }

        // N28: X (Twitter) notification test: rides the real X brand path (white X identity, sender/text,
        // inline RemoteInput reply).
        LiveSourceRow(
            icon = Icons.Rounded.ChatBubble,
            title = "Prueba de notificación de X",
            subtitle = when {
                status.lastXReply != null -> "Respuesta recibida: \"${status.lastXReply}\""
                lastXTest != null -> "Publicado: $lastXTest · abre la isla para responder"
                else -> "Publica una notificación de X con Reply inline"
            },
        ) {
            DockButton(
                icon = Icons.Rounded.Send,
                label = if (status.lastXReply == null) "Publicar" else "Otra vez",
                onClick = {
                    postWhatsApp {
                        graph.onXTestPosted()
                        lastXTest = if (XTest.postMessage(context)) XTest.DEFAULT_SENDER else null
                    }
                },
                style = DockButtonStyle.Outline,
                height = 34.dp,
            )
        }

        // N28: Instagram notification test: rides the real Instagram brand path (pink camera identity,
        // sender/text, inline RemoteInput reply).
        LiveSourceRow(
            icon = Icons.Rounded.ChatBubble,
            title = "Prueba de notificación de Instagram",
            subtitle = when {
                status.lastInstagramReply != null -> "Respuesta recibida: \"${status.lastInstagramReply}\""
                lastInstagramTest != null -> "Publicado: $lastInstagramTest · abre la isla para responder"
                else -> "Publica una notificación de Instagram con Reply inline"
            },
        ) {
            DockButton(
                icon = Icons.Rounded.Send,
                label = if (status.lastInstagramReply == null) "Publicar" else "Otra vez",
                onClick = {
                    postWhatsApp {
                        graph.onInstagramTestPosted()
                        lastInstagramTest = if (InstagramTest.postMessage(context)) InstagramTest.DEFAULT_SENDER else null
                    }
                },
                style = DockButtonStyle.Outline,
                height = 34.dp,
            )
        }

        // N29: additional social notification tests (Threads, Facebook, TikTok, LinkedIn, Reddit,
        // Pinterest, Bluesky and the official Mastodon client), each riding its real brand path.
        SocialTestRow(
            title = "Prueba de notificación de Threads",
            reply = status.lastThreadsReply,
            posted = socialPosted["threads"],
            defaultSubtitle = "Publica una notificación de Threads con Reply inline",
        ) {
            postWhatsApp {
                graph.onThreadsTestPosted()
                if (ThreadsTest.postMessage(context)) socialPosted = socialPosted + ("threads" to ThreadsTest.DEFAULT_SENDER)
            }
        }
        SocialTestRow(
            title = "Prueba de notificación de Facebook",
            reply = status.lastFacebookReply,
            posted = socialPosted["facebook"],
            defaultSubtitle = "Publica una notificación de Facebook con Reply inline",
        ) {
            postWhatsApp {
                graph.onFacebookTestPosted()
                if (FacebookTest.postMessage(context)) socialPosted = socialPosted + ("facebook" to FacebookTest.DEFAULT_SENDER)
            }
        }
        SocialTestRow(
            title = "Prueba de notificación de TikTok",
            reply = status.lastTikTokReply,
            posted = socialPosted["tiktok"],
            defaultSubtitle = "Publica una notificación de TikTok con Reply inline",
        ) {
            postWhatsApp {
                graph.onTikTokTestPosted()
                if (TikTokTest.postMessage(context)) socialPosted = socialPosted + ("tiktok" to TikTokTest.DEFAULT_SENDER)
            }
        }
        SocialTestRow(
            title = "Prueba de notificación de LinkedIn",
            reply = status.lastLinkedInReply,
            posted = socialPosted["linkedin"],
            defaultSubtitle = "Publica una notificación de LinkedIn con Reply inline",
        ) {
            postWhatsApp {
                graph.onLinkedInTestPosted()
                if (LinkedInTest.postMessage(context)) socialPosted = socialPosted + ("linkedin" to LinkedInTest.DEFAULT_SENDER)
            }
        }
        SocialTestRow(
            title = "Prueba de notificación de Reddit",
            reply = status.lastRedditReply,
            posted = socialPosted["reddit"],
            defaultSubtitle = "Publica una notificación de Reddit con Reply inline",
        ) {
            postWhatsApp {
                graph.onRedditTestPosted()
                if (RedditTest.postMessage(context)) socialPosted = socialPosted + ("reddit" to RedditTest.DEFAULT_SENDER)
            }
        }
        SocialTestRow(
            title = "Prueba de notificación de Pinterest",
            reply = status.lastPinterestReply,
            posted = socialPosted["pinterest"],
            defaultSubtitle = "Publica una notificación de Pinterest con Reply inline",
        ) {
            postWhatsApp {
                graph.onPinterestTestPosted()
                if (PinterestTest.postMessage(context)) socialPosted = socialPosted + ("pinterest" to PinterestTest.DEFAULT_SENDER)
            }
        }
        SocialTestRow(
            title = "Prueba de notificación de Bluesky",
            reply = status.lastBlueskyReply,
            posted = socialPosted["bluesky"],
            defaultSubtitle = "Publica una notificación de Bluesky con Reply inline",
        ) {
            postWhatsApp {
                graph.onBlueskyTestPosted()
                if (BlueskyTest.postMessage(context)) socialPosted = socialPosted + ("bluesky" to BlueskyTest.DEFAULT_SENDER)
            }
        }
        SocialTestRow(
            title = "Prueba de notificación de Mastodon",
            reply = status.lastMastodonReply,
            posted = socialPosted["mastodon"],
            defaultSubtitle = "Publica una notificación de Mastodon con Reply inline",
        ) {
            postWhatsApp {
                graph.onMastodonTestPosted()
                if (MastodonTest.postMessage(context)) socialPosted = socialPosted + ("mastodon" to MastodonTest.DEFAULT_SENDER)
            }
        }

        // N1: posts a notification from this app with a real RemoteInput "Reply" action; reply from the
        // island and the received text shows up here (and in logcat as "IslandReply").
        LiveSourceRow(
            icon = Icons.AutoMirrored.Rounded.Reply,
            title = "Inline reply test",
            subtitle = when {
                status.lastReply != null -> "Reply received: “${status.lastReply}”"
                else -> "Post a test notification, open the island and reply"
            },
        ) {
            DockButton(
                icon = Icons.Rounded.Send,
                label = if (status.lastReply == null) "Post" else "Again",
                onClick = {
                    val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                        PackageManager.PERMISSION_GRANTED
                    if (needsPermission) {
                        flowRule.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        graph.onTestReplyPosted()
                        ReplyTest.post(context)
                    }
                },
                style = DockButtonStyle.Outline,
                height = 34.dp,
            )
        }

        // Weather card test: posts a weather notification from a weather source so WeatherSource parses it
        // exactly like the phone weather app's notification (cycles partly cloudy / rain / snow presets).
        LiveSourceRow(
            icon = Icons.Rounded.WbSunny,
            title = "Weather test",
            subtitle = lastWeatherTest?.let { "Synced: $it" }
                ?: "Posts a weather notification read by WeatherSource",
        ) {
            DockButton(
                icon = Icons.Rounded.Send,
                label = if (lastWeatherTest == null) "Post" else "Next",
                onClick = {
                    val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                        PackageManager.PERMISSION_GRANTED
                    if (needsPermission) {
                        weatherRule.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        lastWeatherTest = WeatherTest.post(context)
                    }
                },
                style = DockButtonStyle.Outline,
                height = 34.dp,
            )
        }

        DockButton(
            icon = if (overlayRunning) Icons.Rounded.CheckCircle else Icons.Rounded.Layers,
            label = if (overlayRunning) "Island live over apps · tap to stop" else "Launch floating island over apps",
            onClick = onOverlayClick,
            modifier = Modifier.fillMaxWidth(),
            style = when {
                overlayRunning -> DockButtonStyle.Active
                permissions.checklist.completed -> DockButtonStyle.Primary
                else -> DockButtonStyle.Outline
            },
        )
    }
}

@Composable
private fun LiveSourceRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.material3.Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.86f),
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = TextStyle(color = IslandColors.TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                maxLines = 1,
            )
            Text(
                text = subtitle,
                style = TextStyle(color = Color.White.copy(alpha = 0.55f), fontSize = 10.5.sp, fontWeight = FontWeight.Medium),
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        trailing()
    }
}

@Composable
private fun LivePill(text: String, content: Color, container: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(container)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = TextStyle(color = content, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold),
            maxLines = 1,
        )
    }
}

/** Debug HUD shown by the Lab: reads animated values directly (recomposes only while visible). */
@Composable
fun IslandDebugHud(
    state: IslandState,
    controller: IslandStageController,
    screenWidthDp: Float,
    modifier: Modifier = Modifier,
) {
    val expandedWidth = com.floatingisland.core.motion.IslandDimens.expandedWidth(screenWidthDp)
    val travel = controller.effectiveTravel()
    val widthDp = lerpF(controller.compactWidth.value, expandedWidth, controller.effectiveWidthTravel())
    val heightDp = lerpF(com.floatingisland.core.motion.IslandDimens.COMPACT_HEIGHT, controller.expandedHeight.value, travel)
    val radiusDp = lerpF(
        com.floatingisland.core.motion.IslandDimens.COMPACT_RADIUS,
        com.floatingisland.core.motion.IslandDimens.EXPANDED_RADIUS,
        controller.effectiveRadiusTravel(),
    )
    val pillAlpha = 1f - rampF(travel, IslandMotionTokens.PILL_FADE_START, IslandMotionTokens.PILL_FADE_END)
    val cardAlpha = rampF(travel, IslandMotionTokens.CARD_FADE_START, IslandMotionTokens.CARD_FADE_END)
    val stateName = when (state) {
        IslandState.Hidden -> "Hidden"
        is IslandState.Compact -> "Compact"
        is IslandState.Expanded -> "Expanded"
        is IslandState.Alert -> "Alert"
        is IslandState.Dismissing -> "Dismissing → ${state.target}"
    }
    val queue = when (state) {
        is IslandState.Compact -> state.queue.size
        is IslandState.Expanded -> state.queue.size
        is IslandState.Alert -> state.queue.size
        is IslandState.Dismissing -> state.queue.size
        IslandState.Hidden -> 0
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xE60B0C14))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        HudLine("STATE   $stateName  ·  queue $queue", Color(0xFFB8F5D4))
        HudLine("travel  ${fmt(travel)}   w ${fmt(widthDp)}dp   h ${fmt(heightDp)}dp", Color(0xFFE9E6FF))
        HudLine("radius  ${fmt(radiusDp)}dp   pill α ${fmt(pillAlpha)}   card α ${fmt(cardAlpha)}", Color(0xFFFFD9A8))
        HudLine("spring  k=${controller.expandSpring.stiffness.roundToInt()}  ζ=${fmt(controller.expandSpring.dampingRatio)}  ×${fmt(controller.motionSpeed)}", Color(0xFF9AD7FF))
    }
}

private fun fmt(v: Float): String = String.format(Locale.US, "%.2f", v)
private fun lerpF(a: Float, b: Float, t: Float): Float = a + (b - a) * t
private fun rampF(value: Float, start: Float, end: Float): Float =
    if (end <= start) (if (value >= end) 1f else 0f) else ((value - start) / (end - start)).coerceIn(0f, 1f)

@Suppress("unused")
private val unusedWidth: androidx.compose.ui.unit.Dp = 0.dp

/** N29: compact Live row used by the additional social notification tests. */
@Composable
private fun SocialTestRow(
    title: String,
    reply: String?,
    posted: String?,
    defaultSubtitle: String,
    onPost: () -> Unit,
) {
    LiveSourceRow(
        icon = Icons.Rounded.ChatBubble,
        title = title,
        subtitle = when {
            reply != null -> "Respuesta recibida: \"$reply\""
            posted != null -> "Publicado: $posted · abre la isla para responder"
            else -> defaultSubtitle
        },
    ) {
        DockButton(
            icon = Icons.Rounded.Send,
            label = if (reply == null && posted == null) "Publicar" else "Otra vez",
            onClick = onPost,
            style = DockButtonStyle.Outline,
            height = 34.dp,
        )
    }
}
