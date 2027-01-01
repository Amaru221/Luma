package com.floatingisland.app.ui.home

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.floatingisland.app.FloatingIslandApp
import com.floatingisland.app.data.AppDrawerRepository
import com.floatingisland.app.data.CardKind
import com.floatingisland.app.data.EntranceEffect
import com.floatingisland.app.data.IconColorOption
import com.floatingisland.app.data.IconEditTarget
import com.floatingisland.app.data.IconSlot
import com.floatingisland.app.data.IdleWidgetStyle
import com.floatingisland.app.data.IslandSettings
import com.floatingisland.app.data.OverlayEngine
import com.floatingisland.app.data.PillStyle
import com.floatingisland.app.data.cardCustomization
import com.floatingisland.app.data.iconColorOption
import com.floatingisland.app.data.iconOptionId
import com.floatingisland.app.data.isSlotCustomized
import com.floatingisland.app.events.PillPolicy
import com.floatingisland.app.events.SystemStatus
import com.floatingisland.app.events.iconSlot
import com.floatingisland.app.events.label
import com.floatingisland.app.events.tickSlot
import com.floatingisland.app.i18n.Text
import com.floatingisland.app.onboarding.OnboardingStore
import com.floatingisland.app.onboarding.rememberPermissionChecklist
import com.floatingisland.app.overlay.OverlayState
import com.floatingisland.app.ui.AppIconImage
import com.floatingisland.app.ui.island.BrandGlyph
import com.floatingisland.app.ui.island.EntranceEffectPreview
import com.floatingisland.app.ui.island.PillStylePreview
import com.floatingisland.app.ui.island.brandDrawable
import com.floatingisland.app.ui.island.brandTint
import com.floatingisland.app.ui.island.entranceEffectDescription
import com.floatingisland.app.ui.island.slotVectorFor
import com.floatingisland.app.ui.onboarding.OnboardingDialog
import com.floatingisland.app.ui.settings.AboutVersionDialog
import com.floatingisland.app.ui.settings.ChoiceCarousel
import com.floatingisland.app.ui.settings.IconSlotEditorDialog
import com.floatingisland.app.ui.settings.IslandSettingsSheet
import com.floatingisland.app.ui.theme.IslandColors
import com.floatingisland.core.model.AppDrawer
import com.floatingisland.core.model.AppDrawerEntry
import com.floatingisland.core.model.AppDrawerTool
import com.floatingisland.core.model.ChatBrand
import com.floatingisland.core.model.TickSlot

/**
 * Redesigned home page: a compact hero card, independent pill cards (toggle + edit), the grouped
 * Mensajería and Sistema sections and a dedicated per-card/widget customization area.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(onOpenDemo: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val graph = remember(context) { (context.applicationContext as FloatingIslandApp).graph }
    val settings by graph.settings.collectAsState()
    val status by graph.status.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    val overlayRunning by OverlayState.running.collectAsState()
    val accessibilityRunning by OverlayState.accessibilityRunning.collectAsState()
    val accessibilityOverlayEnabled by OverlayState.accessibilityOverlayEnabled.collectAsState()
    val useAccessibility = settings.overlayEngine != OverlayEngine.System &&
        (accessibilityRunning || OverlayState.isAccessibilityEnabled(context))
    val accessibilityActive = useAccessibility && accessibilityRunning && accessibilityOverlayEnabled
    val overlayActive = overlayRunning || accessibilityActive
    val accessibilityEnabled = OverlayState.isAccessibilityEnabled(context)
    var awaitingOverlayPermission by remember { mutableStateOf(false) }
    var awaitingAccessibilityEnable by remember { mutableStateOf(false) }
    var showAppearance by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var iconEditTarget by remember { mutableStateOf<IconEditTarget?>(null) }
    var cardPanelKind by remember { mutableStateOf<CardKind?>(null) }
    var onboardingCompleted by remember { mutableStateOf(OnboardingStore.isCompleted(context)) }
    var showOnboarding by remember { mutableStateOf(false) }
    var showPillOrder by remember { mutableStateOf(false) }
    var showAppDrawerPicker by remember { mutableStateOf(false) }
    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    val micPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        micGranted = granted
    }
    val permissions = rememberPermissionChecklist(context)
    val weather by graph.weather.collectAsState()
    val weatherOnline by graph.weatherOnline.collectAsState()
    var locationGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    val locationRule = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        locationGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        // After the answer (allowed or denied) refresh: allowed uses GPS, denied keeps the IP notice.
        graph.refreshWeatherOnline(force = true)
    }

    LaunchedEffect(Unit) { graph.refreshAccess() }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                graph.refreshAccess()
                locationGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                if (awaitingOverlayPermission) {
                    awaitingOverlayPermission = false
                    if (Settings.canDrawOverlays(context)) OverlayState.start(context)
                }
                if (awaitingAccessibilityEnable) {
                    awaitingAccessibilityEnable = false
                    if (OverlayState.isAccessibilityEnabled(context)) OverlayState.start(context)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val onToggleOverlay: () -> Unit = {
        when {
            overlayActive -> OverlayState.stop(context)
            useAccessibility -> OverlayState.start(context)
            settings.overlayEngine == OverlayEngine.System -> {
                if (Settings.canDrawOverlays(context)) {
                    OverlayState.start(context)
                } else {
                    awaitingOverlayPermission = true
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}"),
                    ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                    runCatching { context.startActivity(intent) }
                }
            }
            else -> {
                awaitingAccessibilityEnable = true
                OverlayState.openAccessibilitySettings(context)
            }
        }
        Unit
    }

    fun update(transform: (IslandSettings) -> IslandSettings) = graph.updateSettings(transform)

    val onboardingVisible = !onboardingCompleted || showOnboarding
    val finishOnboarding: (Boolean) -> Unit = { launch ->
        if (launch) {
            if (!overlayActive) onToggleOverlay() else OverlayState.start(context)
        }
        OnboardingStore.markCompleted(context)
        onboardingCompleted = true
        showOnboarding = false
    }

    val scheme = MaterialTheme.colorScheme
    val drawerEntries = remember(context, settings.appDrawerEntries) {
        AppDrawerRepository.entriesForSelection(context, settings.appDrawerEntries)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0D1020), Color(0xFF141529), Color(0xFF090A13))
                )
            )
    ) {
        // Ambient brand glows behind the scroll content.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(300.dp)
                .offset(x = 80.dp, y = (-90).dp)
                .background(
                    Brush.radialGradient(
                        listOf(scheme.primary.copy(alpha = 0.20f), Color.Transparent)
                    )
                ),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .size(280.dp)
                .offset(x = (-110).dp, y = 120.dp)
                .background(
                    Brush.radialGradient(
                        listOf(scheme.tertiary.copy(alpha = 0.12f), Color.Transparent)
                    )
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(10.dp))

            // ---------------------------------------------------------------- header
            Row(verticalAlignment = Alignment.CenterVertically) {
                com.floatingisland.app.ui.brand.LumaMark(size = 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Luma",
                        style = TextStyle(
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp,
                        ),
                    )
                    Text(
                        text = "Tu isla dinámica sobre cualquier app",
                        style = TextStyle(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // ---------------------------------------------------------------- hero status card
            HomeGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                active = overlayActive,
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(if (overlayActive) IslandColors.Mint.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.06f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (overlayActive) 11.dp else 9.dp)
                                    .clip(CircleShape)
                                    .background(if (overlayActive) IslandColors.MintBright else Color.White.copy(alpha = 0.34f)),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (overlayActive) "Isla flotante activa" else "Isla flotante detenida",
                                style = TextStyle(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = (-0.2).sp,
                                ),
                            )
                            Text(
                                text = if (overlayActive) {
                                    "Motor ${settings.overlayEngine.label} · oculta mientras Luma está en primer plano"
                                } else {
                                    "Motor ${settings.overlayEngine.label} · se muestra sobre otras apps"
                                },
                                style = TextStyle(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 11.5.sp,
                                    lineHeight = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        StatusPill("Accesibilidad", accessibilityEnabled)
                        StatusPill("Notificaciones", status.notificationListenerConnected || status.notificationAccess)
                        PermissionPill(
                            text = "Revisar permisos · ${permissions.checklist.doneCount} de ${permissions.checklist.requiredCount}",
                            done = permissions.checklist.doneCount >= permissions.checklist.requiredCount,
                            onClick = { showOnboarding = true },
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = onToggleOverlay,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(50),
                    ) {
                        Icon(
                            imageVector = if (overlayActive) Icons.Rounded.Layers else Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (overlayActive) "Detener isla flotante" else "Activar isla flotante sobre apps",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            AppearanceButton(onClick = { showAppearance = true })

            // ---------------------------------------------------------------- pills grid
            HomeSectionHeader(
                title = "Píldoras",
                subtitle = "Accesos rápidos: activa y edita las píldoras principales con el botón Editar.",
                icon = Icons.Rounded.Bolt,
                trailing = { HomeCountChip(text = "${enabledMainPillCount(settings)}/6") },
            )
            val schemeColors = MaterialTheme.colorScheme
            HomeTileRow {
                PillTile(
                    icon = slotVectorFor(IconSlot.Charging, settings.iconOptionId(IconSlot.Charging), off = !settings.pillChargingEnabled),
                    tint = tileTint(settings, IconSlot.Charging, settings.pillChargingEnabled, schemeColors.primary, schemeColors.onSurfaceVariant),
                    container = tileContainer(settings, IconSlot.Charging, settings.pillChargingEnabled, schemeColors.primary),
                    title = "Carga",
                    subtitle = "Rayo, porcentaje y anillo verde",
                    checked = settings.pillChargingEnabled,
                    onCheckedChange = { value -> update { it.copy(pillChargingEnabled = value) } },
                    onEdit = { iconEditTarget = IconEditTarget(IconSlot.Charging, TickSlot.Charging) },
                    modifier = Modifier.weight(1f),
                )
                PillTile(
                    icon = slotVectorFor(IconSlot.IdleWeather, settings.iconOptionId(IconSlot.IdleWeather), off = !settings.idlePillEnabled),
                    tint = tileTint(settings, IconSlot.IdleWeather, settings.idlePillEnabled, schemeColors.primary, schemeColors.onSurfaceVariant),
                    container = tileContainer(settings, IconSlot.IdleWeather, settings.idlePillEnabled, schemeColors.primary),
                    title = "Reposo",
                    subtitle = "Reloj y batería sin eventos",
                    checked = settings.idlePillEnabled,
                    onCheckedChange = { value -> update { it.copy(idlePillEnabled = value) } },
                    onEdit = { iconEditTarget = IconEditTarget(IconSlot.IdleWeather, null) },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(10.dp))
            HomeTileRow {
                PillTile(
                    icon = slotVectorFor(IconSlot.Call, settings.iconOptionId(IconSlot.Call), off = !settings.pillCallsEnabled),
                    tint = tileTint(settings, IconSlot.Call, settings.pillCallsEnabled, schemeColors.primary, schemeColors.onSurfaceVariant),
                    container = tileContainer(settings, IconSlot.Call, settings.pillCallsEnabled, schemeColors.primary),
                    title = "Llamada",
                    subtitle = "Teléfono y VoIP · responder o colgar",
                    checked = settings.pillCallsEnabled,
                    onCheckedChange = { value -> update { it.copy(pillCallsEnabled = value) } },
                    onEdit = { iconEditTarget = IconEditTarget(IconSlot.Call, TickSlot.Calls) },
                    modifier = Modifier.weight(1f),
                )
                PillTile(
                    icon = slotVectorFor(IconSlot.Flashlight, settings.iconOptionId(IconSlot.Flashlight), off = !settings.pillFlashlightEnabled),
                    tint = tileTint(settings, IconSlot.Flashlight, settings.pillFlashlightEnabled, schemeColors.primary, schemeColors.onSurfaceVariant),
                    container = tileContainer(settings, IconSlot.Flashlight, settings.pillFlashlightEnabled, schemeColors.primary),
                    title = "Linterna",
                    subtitle = "Píldora y tarjeta con brillo real",
                    checked = settings.pillFlashlightEnabled,
                    onCheckedChange = { value -> update { it.copy(pillFlashlightEnabled = value) } },
                    onEdit = { iconEditTarget = IconEditTarget(IconSlot.Flashlight, null) },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(10.dp))
            HomeTileRow {
                PillTile(
                    icon = slotVectorFor(IconSlot.Volume, settings.iconOptionId(IconSlot.Volume), off = !settings.pillVolumeEnabled),
                    tint = tileTint(settings, IconSlot.Volume, settings.pillVolumeEnabled, schemeColors.primary, schemeColors.onSurfaceVariant),
                    container = tileContainer(settings, IconSlot.Volume, settings.pillVolumeEnabled, schemeColors.primary),
                    title = "Volumen",
                    subtitle = "HUD del volumen del sistema",
                    checked = settings.pillVolumeEnabled,
                    onCheckedChange = { value -> update { it.copy(pillVolumeEnabled = value) } },
                    onEdit = { iconEditTarget = IconEditTarget(IconSlot.Volume, null) },
                    modifier = Modifier.weight(1f),
                )
                PillTile(
                    icon = slotVectorFor(IconSlot.Tailscale, settings.iconOptionId(IconSlot.Tailscale), off = !settings.tailscalePillEnabled),
                    tint = tileTint(settings, IconSlot.Tailscale, settings.tailscalePillEnabled, schemeColors.primary, schemeColors.onSurfaceVariant),
                    container = tileContainer(settings, IconSlot.Tailscale, settings.tailscalePillEnabled, schemeColors.primary),
                    title = "Tailscale",
                    subtitle = "Conectar y desconectar la VPN",
                    checked = settings.tailscalePillEnabled,
                    onCheckedChange = { value -> update { it.copy(tailscalePillEnabled = value) } },
                    onEdit = { iconEditTarget = IconEditTarget(IconSlot.Tailscale, null) },
                    modifier = Modifier.weight(1f),
                )
            }

            // ---------------------------------------------------------------- Mensajería
            val chatEnabled = listOf(
                settings.whatsappMessagesEnabled, settings.telegramMessagesEnabled,
                settings.signalMessagesEnabled, settings.discordMessagesEnabled,
            ).count { it }
            val socialEnabled = listOf(
                settings.xNotificationsEnabled, settings.instagramNotificationsEnabled,
                settings.threadsNotificationsEnabled, settings.facebookNotificationsEnabled,
                settings.tiktokNotificationsEnabled, settings.linkedinNotificationsEnabled,
                settings.redditNotificationsEnabled, settings.pinterestNotificationsEnabled,
                settings.blueskyNotificationsEnabled, settings.mastodonNotificationsEnabled,
            ).count { it }
            HomeSectionHeader(
                title = "Mensajería",
                subtitle = "Mensajes de chat y redes sociales con remitente, vista previa y respuesta inline.",
                icon = Icons.Rounded.ChatBubble,
                trailing = { HomeCountChip(text = "${chatEnabled + socialEnabled}/14") },
            )
            HomeAccordion(
                title = "Chats",
                icon = Icons.Rounded.ChatBubble,
                subtitle = "WhatsApp, Telegram, Signal y Discord",
                summary = "$chatEnabled de 4 activos",
                initiallyExpanded = true,
            ) {
                ChatRow(
                    title = "Mensajes de WhatsApp",
                    subtitle = "Mensajes con remitente y respuesta inline de WhatsApp y Business",
                    checked = settings.whatsappMessagesEnabled,
                    onCheckedChange = { value -> update { it.copy(whatsappMessagesEnabled = value) } },
                    settings = settings,
                    slot = IconSlot.Message,
                    tickSlot = TickSlot.WhatsAppMessages,
                    brand = ChatBrand.WhatsApp,
                    onEdit = { iconEditTarget = it },
                )
                HomeRowDivider()
                ChatRow(
                    title = "Mensajes de Telegram",
                    subtitle = "Mensajes con remitente y respuesta inline de Telegram, X y Plus",
                    checked = settings.telegramMessagesEnabled,
                    onCheckedChange = { value -> update { it.copy(telegramMessagesEnabled = value) } },
                    settings = settings,
                    slot = IconSlot.Message,
                    tickSlot = TickSlot.TelegramMessages,
                    brand = ChatBrand.Telegram,
                    onEdit = { iconEditTarget = it },
                )
                HomeRowDivider()
                ChatRow(
                    title = "Mensajes de Signal",
                    subtitle = "Mensajes con remitente y respuesta inline de Signal",
                    checked = settings.signalMessagesEnabled,
                    onCheckedChange = { value -> update { it.copy(signalMessagesEnabled = value) } },
                    settings = settings,
                    slot = IconSlot.Message,
                    tickSlot = TickSlot.SignalMessages,
                    brand = ChatBrand.Signal,
                    onEdit = { iconEditTarget = it },
                )
                HomeRowDivider()
                ChatRow(
                    title = "Mensajes de Discord",
                    subtitle = "Mensajes directos de Discord con remitente y respuesta inline si la app la ofrece",
                    checked = settings.discordMessagesEnabled,
                    onCheckedChange = { value -> update { it.copy(discordMessagesEnabled = value) } },
                    settings = settings,
                    slot = IconSlot.Message,
                    tickSlot = TickSlot.DiscordMessages,
                    brand = ChatBrand.Discord,
                    onEdit = { iconEditTarget = it },
                )
            }
            Spacer(Modifier.height(8.dp))
            HomeAccordion(
                title = "Redes sociales",
                icon = Icons.Rounded.Public,
                subtitle = "X, Instagram, Threads, Facebook, TikTok, LinkedIn, Reddit, Pinterest, Bluesky y Mastodon",
                summary = "$socialEnabled de 10 activas",
                initiallyExpanded = false,
            ) {
                SocialRow(
                    title = "Notificaciones de X",
                    subtitle = "Mensajes directos, menciones y avisos de X (Twitter) con respuesta inline si la app la ofrece",
                    checked = settings.xNotificationsEnabled,
                    onCheckedChange = { value -> update { it.copy(xNotificationsEnabled = value) } },
                    settings = settings,
                    tickSlot = TickSlot.XNotifications,
                    brand = ChatBrand.X,
                    onEdit = { iconEditTarget = it },
                )
                HomeRowDivider()
                SocialRow(
                    title = "Notificaciones de Instagram",
                    subtitle = "Mensajes directos, me gusta, comentarios y seguidores de Instagram",
                    checked = settings.instagramNotificationsEnabled,
                    onCheckedChange = { value -> update { it.copy(instagramNotificationsEnabled = value) } },
                    settings = settings,
                    tickSlot = TickSlot.InstagramNotifications,
                    brand = ChatBrand.Instagram,
                    onEdit = { iconEditTarget = it },
                )
                HomeRowDivider()
                SocialRow(
                    title = "Notificaciones de Threads",
                    subtitle = "Mensajes directos, respuestas y menciones de Threads",
                    checked = settings.threadsNotificationsEnabled,
                    onCheckedChange = { value -> update { it.copy(threadsNotificationsEnabled = value) } },
                    settings = settings,
                    tickSlot = TickSlot.ThreadsNotifications,
                    brand = ChatBrand.Threads,
                    onEdit = { iconEditTarget = it },
                )
                HomeRowDivider()
                SocialRow(
                    title = "Notificaciones de Facebook",
                    subtitle = "Comentarios, menciones, mensajes y avisos de Facebook",
                    checked = settings.facebookNotificationsEnabled,
                    onCheckedChange = { value -> update { it.copy(facebookNotificationsEnabled = value) } },
                    settings = settings,
                    tickSlot = TickSlot.FacebookNotifications,
                    brand = ChatBrand.Facebook,
                    onEdit = { iconEditTarget = it },
                )
                HomeRowDivider()
                SocialRow(
                    title = "Notificaciones de TikTok",
                    subtitle = "Me gusta, comentarios, seguidores y mensajes de TikTok",
                    checked = settings.tiktokNotificationsEnabled,
                    onCheckedChange = { value -> update { it.copy(tiktokNotificationsEnabled = value) } },
                    settings = settings,
                    tickSlot = TickSlot.TikTokNotifications,
                    brand = ChatBrand.TikTok,
                    onEdit = { iconEditTarget = it },
                )
                HomeRowDivider()
                SocialRow(
                    title = "Notificaciones de LinkedIn",
                    subtitle = "Mensajes, invitaciones, menciones y avisos de LinkedIn",
                    checked = settings.linkedinNotificationsEnabled,
                    onCheckedChange = { value -> update { it.copy(linkedinNotificationsEnabled = value) } },
                    settings = settings,
                    tickSlot = TickSlot.LinkedInNotifications,
                    brand = ChatBrand.LinkedIn,
                    onEdit = { iconEditTarget = it },
                )
                HomeRowDivider()
                SocialRow(
                    title = "Notificaciones de Reddit",
                    subtitle = "Respuestas, menciones, mensajes y avisos de Reddit",
                    checked = settings.redditNotificationsEnabled,
                    onCheckedChange = { value -> update { it.copy(redditNotificationsEnabled = value) } },
                    settings = settings,
                    tickSlot = TickSlot.RedditNotifications,
                    brand = ChatBrand.Reddit,
                    onEdit = { iconEditTarget = it },
                )
                HomeRowDivider()
                SocialRow(
                    title = "Notificaciones de Pinterest",
                    subtitle = "Notificaciones y mensajes de Pinterest",
                    checked = settings.pinterestNotificationsEnabled,
                    onCheckedChange = { value -> update { it.copy(pinterestNotificationsEnabled = value) } },
                    settings = settings,
                    tickSlot = TickSlot.PinterestNotifications,
                    brand = ChatBrand.Pinterest,
                    onEdit = { iconEditTarget = it },
                )
                HomeRowDivider()
                SocialRow(
                    title = "Notificaciones de Bluesky",
                    subtitle = "Menciones, respuestas, me gusta y mensajes de Bluesky",
                    checked = settings.blueskyNotificationsEnabled,
                    onCheckedChange = { value -> update { it.copy(blueskyNotificationsEnabled = value) } },
                    settings = settings,
                    tickSlot = TickSlot.BlueskyNotifications,
                    brand = ChatBrand.Bluesky,
                    onEdit = { iconEditTarget = it },
                )
                HomeRowDivider()
                SocialRow(
                    title = "Notificaciones de Mastodon",
                    subtitle = "Menciones, respuestas, mensajes directos y avisos del cliente oficial de Mastodon",
                    checked = settings.mastodonNotificationsEnabled,
                    onCheckedChange = { value -> update { it.copy(mastodonNotificationsEnabled = value) } },
                    settings = settings,
                    tickSlot = TickSlot.MastodonNotifications,
                    brand = ChatBrand.Mastodon,
                    onEdit = { iconEditTarget = it },
                )
            }

            // ---------------------------------------------------------------- Sistema
            val extraEnabled = listOf(
                settings.alertFullChargeEnabled, settings.alertLowBatteryEnabled,
                settings.lockPillsEnabled, settings.statusPulsesEnabled,
            ).count { it }
            val callsEnabled = listOf(
                settings.pillCallsEnabled, settings.whatsappCallsEnabled, settings.telegramCallsEnabled,
                settings.signalCallsEnabled, settings.discordCallsEnabled,
            ).count { it }
            val mediaEnabled = listOf(
                settings.pillMediaEnabled, settings.pillFlashlightEnabled, settings.pillVolumeEnabled,
            ).count { it }
            val netEnabled = listOf(settings.tailscalePillEnabled, settings.pillWeatherEnabled).count { it }
            val navEnabled = listOf(
                settings.pillNotificationsEnabled, settings.pillBrowserEnabled, settings.pillNavigationEnabled,
            ).count { it }
            HomeSectionHeader(
                title = "Sistema",
                subtitle = "Avisos extra, llamadas, música, linterna, volumen, red y tiempo.",
                icon = Icons.Rounded.Tune,
                trailing = {
                    HomeCountChip(text = "${extraEnabled + callsEnabled + mediaEnabled + netEnabled + navEnabled}/17")
                },
            )
            HomeAccordion(
                title = "Avisos extra",
                icon = Icons.Rounded.Notifications,
                subtitle = "Carga completa, batería baja, bloqueo y estados del sistema",
                summary = "$extraEnabled de 4 activos",
                initiallyExpanded = false,
            ) {
                FeatureRow(
                    icon = Icons.Rounded.BatteryFull,
                    title = "Aviso de carga completa",
                    subtitle = "Pulso al alcanzar el 100 % de carga",
                    checked = settings.alertFullChargeEnabled,
                    onCheckedChange = { value -> update { it.copy(alertFullChargeEnabled = value) } },
                    onEdit = { iconEditTarget = IconEditTarget(null, TickSlot.FullCharge) },
                )
                HomeRowDivider()
                FeatureRow(
                    icon = Icons.Rounded.BatteryAlert,
                    title = "Aviso de batería baja",
                    subtitle = "Pulso al bajar del 15 % de batería",
                    checked = settings.alertLowBatteryEnabled,
                    onCheckedChange = { value -> update { it.copy(alertLowBatteryEnabled = value) } },
                    bubbleIcon = slotVectorFor(IconSlot.LowBattery, settings.iconOptionId(IconSlot.LowBattery), off = !settings.alertLowBatteryEnabled),
                    tint = tileTint(settings, IconSlot.LowBattery, settings.alertLowBatteryEnabled, scheme.primary, scheme.onSurfaceVariant),
                    container = tileContainer(settings, IconSlot.LowBattery, settings.alertLowBatteryEnabled, scheme.primary),
                    onEdit = { iconEditTarget = IconEditTarget(IconSlot.LowBattery, TickSlot.LowBattery) },
                )
                HomeRowDivider()
                FeatureRow(
                    icon = Icons.Rounded.Lock,
                    title = "Bloqueo / desbloqueo",
                    subtitle = "Pulso con candado animado (se cierra al bloquear y se abre, al revés, al desbloquear) y tic, también en la pantalla de bloqueo",
                    checked = settings.lockPillsEnabled,
                    onCheckedChange = { value -> update { it.copy(lockPillsEnabled = value) } },
                    bubbleIcon = slotVectorFor(IconSlot.LockPulse, settings.iconOptionId(IconSlot.LockPulse), off = !settings.lockPillsEnabled),
                    tint = tileTint(settings, IconSlot.LockPulse, settings.lockPillsEnabled, scheme.primary, scheme.onSurfaceVariant),
                    container = tileContainer(settings, IconSlot.LockPulse, settings.lockPillsEnabled, scheme.primary),
                    onEdit = { iconEditTarget = IconEditTarget(IconSlot.LockPulse, TickSlot.LockPulse) },
                )
                HomeRowDivider()
                FeatureRow(
                    icon = Icons.Rounded.Wifi,
                    title = "Avisos de estado del sistema",
                    subtitle = "Avisos con icono + tic; elige abajo cuáles quieres ver.",
                    checked = settings.statusPulsesEnabled,
                    onCheckedChange = { value -> update { it.copy(statusPulsesEnabled = value) } },
                )
                if (settings.statusPulsesEnabled) {
                    StatusPulseCheckList(
                        settings = settings,
                        onEditIcon = { iconEditTarget = it },
                        onToggle = { statusPulse, checked ->
                            update { current ->
                                current.copy(
                                    disabledStatusPulses = if (checked) {
                                        current.disabledStatusPulses - statusPulse.name
                                    } else {
                                        current.disabledStatusPulses + statusPulse.name
                                    },
                                )
                            }
                        },
                        onToggleAll = { enableAll ->
                            update { current ->
                                current.copy(
                                    disabledStatusPulses = if (enableAll) {
                                        emptySet()
                                    } else {
                                        SystemStatus.entries.map { it.name }.toSet()
                                    },
                                )
                            }
                        },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            HomeAccordion(
                title = "Llamadas",
                icon = Icons.Rounded.Call,
                subtitle = "Teléfono y llamadas VoIP con responder, colgar o silenciar",
                summary = "$callsEnabled de 5 activas",
            ) {
                CallRow(
                    title = "Llamadas",
                    subtitle = "Principal · telefonillo y tiempo; al ampliar: responder, colgar o silenciar",
                    checked = settings.pillCallsEnabled,
                    onCheckedChange = { value -> update { it.copy(pillCallsEnabled = value) } },
                    settings = settings,
                    tickSlot = TickSlot.Calls,
                    onEdit = { iconEditTarget = it },
                )
                HomeRowDivider()
                CallRow(
                    title = "Llamadas de WhatsApp",
                    subtitle = "Píldora de llamada con Responder / Colgar / Silenciar (voz o vídeo)",
                    checked = settings.whatsappCallsEnabled,
                    onCheckedChange = { value -> update { it.copy(whatsappCallsEnabled = value) } },
                    settings = settings,
                    tickSlot = TickSlot.WhatsAppCalls,
                    brand = ChatBrand.WhatsApp,
                    onEdit = { iconEditTarget = it },
                )
                HomeRowDivider()
                CallRow(
                    title = "Llamadas de Telegram",
                    subtitle = "Píldora de llamada con Responder / Colgar / Silenciar (voz o vídeo)",
                    checked = settings.telegramCallsEnabled,
                    onCheckedChange = { value -> update { it.copy(telegramCallsEnabled = value) } },
                    settings = settings,
                    tickSlot = TickSlot.TelegramCalls,
                    brand = ChatBrand.Telegram,
                    onEdit = { iconEditTarget = it },
                )
                HomeRowDivider()
                CallRow(
                    title = "Llamadas de Signal",
                    subtitle = "Píldora de llamada con Responder / Colgar / Silenciar (voz o vídeo)",
                    checked = settings.signalCallsEnabled,
                    onCheckedChange = { value -> update { it.copy(signalCallsEnabled = value) } },
                    settings = settings,
                    tickSlot = TickSlot.SignalCalls,
                    brand = ChatBrand.Signal,
                    onEdit = { iconEditTarget = it },
                )
                HomeRowDivider()
                CallRow(
                    title = "Llamadas de Discord",
                    subtitle = "Píldora de llamada con Responder / Colgar / Silenciar (voz o vídeo)",
                    checked = settings.discordCallsEnabled,
                    onCheckedChange = { value -> update { it.copy(discordCallsEnabled = value) } },
                    settings = settings,
                    tickSlot = TickSlot.DiscordCalls,
                    brand = ChatBrand.Discord,
                    onEdit = { iconEditTarget = it },
                )
            }
            Spacer(Modifier.height(8.dp))
            HomeAccordion(
                title = "Música, linterna y volumen",
                icon = Icons.Rounded.MusicNote,
                subtitle = "Reproductor y controles rápidos del sistema",
                summary = "$mediaEnabled de 3 activos",
            ) {
                FeatureRow(
                    icon = Icons.Rounded.MusicNote,
                    title = "Reproductor (música y vídeo)",
                    subtitle = "Canción o vídeo activos (YouTube, Flow…) con play/pausa, anterior/siguiente, avanzar y aleatorio",
                    checked = settings.pillMediaEnabled,
                    onCheckedChange = { value -> update { it.copy(pillMediaEnabled = value) } },
                )
                HomeRowDivider()
                FeatureRow(
                    icon = Icons.Rounded.FlashlightOn,
                    title = "Linterna",
                    subtitle = "Píldora y tarjeta con interruptor real y brillo",
                    checked = settings.pillFlashlightEnabled,
                    onCheckedChange = { value -> update { it.copy(pillFlashlightEnabled = value) } },
                    bubbleIcon = slotVectorFor(IconSlot.Flashlight, settings.iconOptionId(IconSlot.Flashlight), off = !settings.pillFlashlightEnabled),
                    tint = tileTint(settings, IconSlot.Flashlight, settings.pillFlashlightEnabled, scheme.primary, scheme.onSurfaceVariant),
                    container = tileContainer(settings, IconSlot.Flashlight, settings.pillFlashlightEnabled, scheme.primary),
                    onEdit = { iconEditTarget = IconEditTarget(IconSlot.Flashlight, null) },
                )
                HomeRowDivider()
                FeatureRow(
                    icon = Icons.Rounded.VolumeUp,
                    title = "Volumen",
                    subtitle = "HUD del volumen real del sistema",
                    checked = settings.pillVolumeEnabled,
                    onCheckedChange = { value -> update { it.copy(pillVolumeEnabled = value) } },
                    bubbleIcon = slotVectorFor(IconSlot.Volume, settings.iconOptionId(IconSlot.Volume), off = !settings.pillVolumeEnabled),
                    tint = tileTint(settings, IconSlot.Volume, settings.pillVolumeEnabled, scheme.primary, scheme.onSurfaceVariant),
                    container = tileContainer(settings, IconSlot.Volume, settings.pillVolumeEnabled, scheme.primary),
                    onEdit = { iconEditTarget = IconEditTarget(IconSlot.Volume, null) },
                )
            }
            Spacer(Modifier.height(8.dp))
            HomeAccordion(
                title = "Red y tiempo",
                icon = Icons.Rounded.Wifi,
                subtitle = "VPN de Tailscale y tarjeta del tiempo del teléfono",
                summary = "$netEnabled de 2 activos",
            ) {
                FeatureRow(
                    icon = Icons.Rounded.Lock,
                    title = "Tailscale",
                    subtitle = "Píldora fija para conectar y desconectar Tailscale con un toque (requiere la app Tailscale instalada)",
                    checked = settings.tailscalePillEnabled,
                    onCheckedChange = { value -> update { it.copy(tailscalePillEnabled = value) } },
                    bubbleIcon = slotVectorFor(IconSlot.Tailscale, settings.iconOptionId(IconSlot.Tailscale), off = !settings.tailscalePillEnabled),
                    tint = tileTint(settings, IconSlot.Tailscale, settings.tailscalePillEnabled, scheme.primary, scheme.onSurfaceVariant),
                    container = tileContainer(settings, IconSlot.Tailscale, settings.tailscalePillEnabled, scheme.primary),
                    onEdit = { iconEditTarget = IconEditTarget(IconSlot.Tailscale, null) },
                )
                HomeRowDivider()
                FeatureRow(
                    icon = Icons.Rounded.WbSunny,
                    title = "Tiempo",
                    subtitle = "App del tiempo del teléfono o respaldo Open-Meteo (aviso IP/GPS abajo)",
                    checked = settings.pillWeatherEnabled,
                    onCheckedChange = { value ->
                        update { it.copy(pillWeatherEnabled = value) }
                        if (value) graph.refreshWeatherOnline(force = false)
                    },
                )
                if (settings.pillWeatherEnabled) {
                    WeatherSourceNotice(
                        reading = weather,
                        online = weatherOnline,
                        locationGranted = locationGranted,
                        onRefresh = { graph.refreshWeatherOnline(force = true) },
                        onUseGps = {
                            if (locationGranted) {
                                graph.refreshWeatherOnline(force = true)
                            } else {
                                locationRule.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                    )
                                )
                            }
                        },
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 10.dp),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            HomeAccordion(
                title = "Notificaciones y navegación",
                icon = Icons.Rounded.Public,
                subtitle = "Notificaciones de apps, navegador y navegación GPS",
                summary = "$navEnabled de 3 activas",
            ) {
                FeatureRow(
                    icon = Icons.Rounded.Notifications,
                    title = "Notificaciones",
                    subtitle = "Mensajes con acciones directas y respuesta inline",
                    checked = settings.pillNotificationsEnabled,
                    onCheckedChange = { value -> update { it.copy(pillNotificationsEnabled = value) } },
                    bubbleIcon = slotVectorFor(IconSlot.Message, settings.iconOptionId(IconSlot.Message), off = !settings.pillNotificationsEnabled),
                    tint = tileTint(settings, IconSlot.Message, settings.pillNotificationsEnabled, scheme.primary, scheme.onSurfaceVariant),
                    container = tileContainer(settings, IconSlot.Message, settings.pillNotificationsEnabled, scheme.primary),
                    onEdit = { iconEditTarget = IconEditTarget(IconSlot.Message, TickSlot.Notifications) },
                )
                HomeRowDivider()
                FeatureRow(
                    icon = Icons.Rounded.Public,
                    title = "Navegador",
                    subtitle = "Muestra notificaciones de Chrome, Firefox, Edge…",
                    checked = settings.pillBrowserEnabled,
                    onCheckedChange = { value -> update { it.copy(pillBrowserEnabled = value) } },
                    bubbleIcon = slotVectorFor(IconSlot.Message, settings.iconOptionId(IconSlot.Message), off = !settings.pillBrowserEnabled),
                    tint = tileTint(settings, IconSlot.Message, settings.pillBrowserEnabled, scheme.primary, scheme.onSurfaceVariant),
                    container = tileContainer(settings, IconSlot.Message, settings.pillBrowserEnabled, scheme.primary),
                    onEdit = { iconEditTarget = IconEditTarget(IconSlot.Message, TickSlot.Browser) },
                )
                HomeRowDivider()
                FeatureRow(
                    icon = Icons.Rounded.TurnRight,
                    title = "Navegación",
                    subtitle = "Notificaciones de Google Maps, Waze y GPS con sus acciones",
                    checked = settings.pillNavigationEnabled,
                    onCheckedChange = { value -> update { it.copy(pillNavigationEnabled = value) } },
                    bubbleIcon = slotVectorFor(IconSlot.Navigation, settings.iconOptionId(IconSlot.Navigation), off = !settings.pillNavigationEnabled),
                    tint = tileTint(settings, IconSlot.Navigation, settings.pillNavigationEnabled, scheme.primary, scheme.onSurfaceVariant),
                    container = tileContainer(settings, IconSlot.Navigation, settings.pillNavigationEnabled, scheme.primary),
                    onEdit = { iconEditTarget = IconEditTarget(IconSlot.Navigation, TickSlot.Navigation) },
                )
            }

            // ---------------------------------------------------------------- Tarjetas y widgets
            val customizedCards = CardKind.entries.count { !settings.cardCustomization(it).isDefault }
            HomeSectionHeader(
                title = "Tarjetas y widgets",
                subtitle = "Personaliza cada tarjeta y widget por separado: acabado, color de acento y estilo del widget en reposo.",
                icon = Icons.Rounded.Layers,
                trailing = { HomeCountChip(text = "$customizedCards/${CardKind.entries.size}") },
            )
            CardKind.entries.chunked(2).forEachIndexed { index, rowKinds ->
                if (index > 0) Spacer(Modifier.height(8.dp))
                HomeTileRow {
                    rowKinds.forEach { kind ->
                        CardWidgetTile(
                            kind = kind,
                            settings = settings,
                            onClick = { cardPanelKind = kind },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (rowKinds.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            // ---------------------------------------------------------------- Isla / comportamiento
            HomeSectionHeader(
                title = "Isla",
                subtitle = "Comportamiento, orden, cajón de apps, reglas, estilo y animación de entrada.",
                icon = Icons.Rounded.Settings,
            )
            HomeAccordion(
                title = "Orden libre de píldoras",
                icon = Icons.Rounded.Tune,
                subtitle = "Define qué píldora tiene prioridad sobre cuál",
                summary = if (settings.hasCustomPillOrder) "Orden personalizado" else "Orden recomendado",
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
                    Text(
                        text = "Arriba = más prioridad. Las píldoras activas se ordenan y desempatan según esta lista.",
                        style = TextStyle(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.5.sp,
                            lineHeight = 15.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HomeActionPill(
                            text = "Editar orden",
                            icon = Icons.Rounded.Tune,
                            onClick = { showPillOrder = true },
                            filled = true,
                        )
                        if (settings.hasCustomPillOrder) {
                            TextButton(onClick = { update { it.copy(pillOrder = emptyList()) } }) {
                                Text("Restablecer orden", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            HomeAccordion(
                title = "Cajón de apps",
                icon = Icons.Rounded.Apps,
                subtitle = "Mantén pulsada la píldora para abrir tus apps y herramientas favoritas (hasta 8)",
                summary = "${drawerEntries.size} accesos",
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
                    if (drawerEntries.isEmpty()) {
                        Text(
                            text = "Sin accesos. Elige hasta 8 apps o herramientas para el cajón.",
                            style = TextStyle(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                    } else {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            drawerEntries.forEach { entry -> DrawerPreviewChip(entry) }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    HomeActionPill(
                        text = "Elegir apps y herramientas",
                        icon = Icons.Rounded.Apps,
                        onClick = { showAppDrawerPicker = true },
                    )
                    val usesRecorder = AppDrawer.toolId(AppDrawerTool.Recorder) in settings.normalizedAppDrawerEntries
                    if (usesRecorder && !micGranted) {
                        TextButton(
                            onClick = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "Permiso de micrófono requerido para la grabadora",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            HomeAccordion(
                title = "Reglas de notificación",
                icon = Icons.Rounded.DoNotDisturbOn,
                subtitle = "No molestar, cooldown por app y tiempo visible de las notificaciones",
            ) {
                FeatureRow(
                    icon = Icons.Rounded.DoNotDisturbOn,
                    title = "Respetar No molestar",
                    subtitle = "No muestra píldoras de notificaciones mientras No molestar está activo; llamadas y carga siguen",
                    checked = settings.respectDndEnabled,
                    onCheckedChange = { value -> update { it.copy(respectDndEnabled = value) } },
                )
                HomeRowDivider()
                Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Text(
                        text = "Cooldown por app",
                        style = TextStyle(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                    Text(
                        text = "Limita cuántas veces se anuncia una misma app seguidas",
                        style = TextStyle(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                    Spacer(Modifier.height(7.dp))
                    ChoiceCarousel {
                        listOf(
                            0 to "Desactivado",
                            15 to "15 s",
                            30 to "30 s",
                            60 to "60 s",
                        ).forEach { (seconds, label) ->
                            FilterChip(
                                selected = settings.normalizedNotificationCooldownSeconds == seconds,
                                onClick = { update { it.copy(notificationCooldownSeconds = seconds) } },
                                label = { Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Medium) },
                            )
                        }
                    }
                }
                HomeRowDivider()
                Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Text(
                        text = "Tiempo visible de las notificaciones",
                        style = TextStyle(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                    Text(
                        text = "Cuánto permanece una píldora de notificación antes de volver a la anterior",
                        style = TextStyle(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                    Spacer(Modifier.height(7.dp))
                    ChoiceCarousel {
                        listOf(
                            3_000L to "3 s",
                            5_000L to "5 s",
                            6_500L to "6,5 s",
                            10_000L to "10 s",
                        ).forEach { (ms, label) ->
                            FilterChip(
                                selected = settings.normalizedNotificationTtlMs == ms,
                                onClick = { update { it.copy(notificationTtlMs = ms) } },
                                label = { Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Medium) },
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            HomeAccordion(
                title = "Estilo de la píldora",
                icon = Icons.Rounded.Palette,
                subtitle = "Cápsula negra clásica o Liquid Glass translúcido",
                summary = settings.pillStyle.label,
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    PillStylePreview(
                        style = settings.pillStyle,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                    ChoiceCarousel {
                        PillStyle.entries.forEach { style ->
                            FilterChip(
                                selected = settings.pillStyle == style,
                                onClick = { update { it.copy(pillStyle = style) } },
                                label = { Text(style.label, fontSize = 12.5.sp, fontWeight = FontWeight.Medium) },
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = settings.pillStyle.description,
                        style = TextStyle(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.5.sp,
                            lineHeight = 15.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            HomeAccordion(
                title = "Animación de entrada",
                icon = Icons.Rounded.AutoAwesome,
                subtitle = "Efecto por defecto al entrar un aviso o abrir una tarjeta",
                summary = settings.entranceEffect.label,
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    EntranceEffectPreview(
                        effect = settings.entranceEffect,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                    ChoiceCarousel {
                        EntranceEffect.entries.forEach { effect ->
                            FilterChip(
                                selected = settings.entranceEffect == effect,
                                onClick = { update { it.copy(entranceEffect = effect) } },
                                label = { Text(effect.label, fontSize = 12.5.sp, fontWeight = FontWeight.Medium) },
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = entranceEffectDescription(settings.entranceEffect),
                        style = TextStyle(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.5.sp,
                            lineHeight = 15.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Cada píldora puede elegir su propia animación de entrada y su color en su panel de personalización.",
                        style = TextStyle(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                }
            }

            // ---------------------------------------------------------------- Pruebas
            HomeSectionHeader(
                title = "Pruebas",
                subtitle = "Demo, Lab y Live: prueba todas las píldoras, animaciones y fuentes reales",
                icon = Icons.Rounded.PlayArrow,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.70f),
                            )
                        )
                    )
                    .clickable(role = Role.Button, onClick = onOpenDemo)
                    .padding(14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Abrir pantalla de pruebas",
                            style = TextStyle(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                        Text(
                            text = "Demo, Lab y Live: prueba todas las píldoras, animaciones y fuentes reales",
                            style = TextStyle(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp,
                                lineHeight = 14.5.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = { showAbout = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(50),
            ) {
                Icon(imageVector = Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
                Text("Acerca de la versión", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
            Spacer(Modifier.height(28.dp))
        }

        // Soft scrim so scrolled content never collides with the status bar icons.
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(34.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0D1020), Color(0xFF0D1020).copy(alpha = 0.86f), Color.Transparent)
                    )
                ),
        )
    }

    if (showAppearance) {
        IslandSettingsSheet(
            settings = settings,
            onUpdate = { transform -> update(transform) },
            onDismiss = { showAppearance = false },
        )
    }

    if (showAbout) {
        AboutVersionDialog(onDismiss = { showAbout = false })
    }

    iconEditTarget?.let { target ->
        IconSlotEditorDialog(
            target = target,
            settings = settings,
            onUpdate = { transform -> update(transform) },
            onDismiss = { iconEditTarget = null },
        )
    }

    cardPanelKind?.let { kind ->
        CardCustomizationPanel(
            kind = kind,
            settings = settings,
            onUpdate = { transform -> update(transform) },
            onDismiss = { cardPanelKind = null },
        )
    }

    if (onboardingVisible) {
        OnboardingDialog(
            onDismiss = { finishOnboarding(false) },
            onLaunchOverlay = { finishOnboarding(true) },
        )
    }

    if (showPillOrder) {
        PillOrderDialog(
            settings = settings,
            onUpdate = { transform -> update(transform) },
            onDismiss = { showPillOrder = false },
        )
    }

    if (showAppDrawerPicker) {
        AppDrawerPickerDialog(
            settings = settings,
            onUpdate = { transform -> update(transform) },
            onDismiss = { showAppDrawerPicker = false },
        )
    }
}

private fun enabledMainPillCount(settings: IslandSettings): Int = listOf(
    settings.pillChargingEnabled,
    settings.idlePillEnabled,
    settings.pillCallsEnabled,
    settings.pillFlashlightEnabled,
    settings.pillVolumeEnabled,
    settings.tailscalePillEnabled,
).count { it }

private fun tileTint(
    settings: IslandSettings,
    slot: IconSlot,
    checked: Boolean,
    active: Color,
    inactive: Color,
): Color {
    val custom = settings.iconColorOption(slot).argb?.let { Color(it) }
    return custom?.let { if (checked) it else it.copy(alpha = 0.58f) } ?: if (checked) active else inactive
}

private fun tileContainer(settings: IslandSettings, slot: IconSlot, checked: Boolean, accent: Color): Color {
    val custom = settings.iconColorOption(slot).argb?.let { Color(it) }
    return custom?.copy(alpha = if (checked) 0.20f else 0.10f)
        ?: accent.copy(alpha = if (checked) 0.18f else 0.07f)
}

@Composable
private fun HomeTileRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

@Composable
private fun AppearanceButton(onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(50),
        color = scheme.surfaceContainerHigh.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.09f)),
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(scheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Apariencia, cámara y overlay",
                modifier = Modifier.weight(1f),
                style = TextStyle(
                    color = scheme.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
            )
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = scheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun PermissionPill(text: String, done: Boolean, onClick: () -> Unit) {
    val container = if (done) IslandColors.Mint.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.07f)
    val content = if (done) IslandColors.MintBright else Color.White.copy(alpha = 0.72f)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(container)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Checklist,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(13.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = text,
            style = TextStyle(color = content, fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
            maxLines = 1,
        )
    }
}

/** One editable row in Mensajería Chats (icon uses brand art and per-pill editor). */
@Composable
private fun ChatRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    settings: IslandSettings,
    slot: IconSlot,
    tickSlot: TickSlot,
    brand: ChatBrand,
    onEdit: (IconEditTarget) -> Unit,
) {
    val showBrand = settings.iconOptionId(slot) == slot.defaultOption
    val custom = settings.iconColorOption(slot).argb?.let { Color(it) }
    val tint = when {
        custom != null -> if (checked) custom else custom.copy(alpha = 0.58f)
        showBrand -> if (checked) brandTint(brand) else brandTint(brand).copy(alpha = 0.55f)
        checked -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val container = when {
        showBrand && brand == ChatBrand.WhatsApp -> Color.Transparent
        custom != null -> custom.copy(alpha = if (checked) 0.20f else 0.10f)
        checked -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.07f)
    }
    FeatureRow(
        icon = Icons.Rounded.ChatBubble,
        title = title,
        subtitle = subtitle,
        checked = checked,
        onCheckedChange = onCheckedChange,
        bubbleIcon = slotVectorFor(slot, settings.iconOptionId(slot), off = !checked),
        tint = tint,
        container = container,
        brand = if (showBrand) brand else null,
        onEdit = { onEdit(IconEditTarget(slot = slot, tickSlot = tickSlot)) },
    )
}

/** One editable row in Redes sociales. */
@Composable
private fun SocialRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    settings: IslandSettings,
    tickSlot: TickSlot,
    brand: ChatBrand,
    onEdit: (IconEditTarget) -> Unit,
) {
    ChatRow(
        title = title,
        subtitle = subtitle,
        checked = checked,
        onCheckedChange = onCheckedChange,
        settings = settings,
        slot = IconSlot.Message,
        tickSlot = tickSlot,
        brand = brand,
        onEdit = onEdit,
    )
}

/** One editable row in Sistema → Llamadas. */
@Composable
private fun CallRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    settings: IslandSettings,
    tickSlot: TickSlot,
    brand: ChatBrand? = null,
    onEdit: (IconEditTarget) -> Unit,
) {
    val custom = settings.iconColorOption(IconSlot.Call).argb?.let { Color(it) }
    val showBrand = brand != null && settings.iconOptionId(IconSlot.Call) == IconSlot.Call.defaultOption
    val tint = when {
        custom != null -> if (checked) custom else custom.copy(alpha = 0.58f)
        showBrand && brand != null -> if (checked) brandTint(brand) else brandTint(brand).copy(alpha = 0.55f)
        checked -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val container = when {
        showBrand && brand == ChatBrand.WhatsApp -> Color.Transparent
        custom != null -> custom.copy(alpha = if (checked) 0.20f else 0.10f)
        checked -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.07f)
    }
    FeatureRow(
        icon = Icons.Rounded.Call,
        title = title,
        subtitle = subtitle,
        checked = checked,
        onCheckedChange = onCheckedChange,
        bubbleIcon = slotVectorFor(IconSlot.Call, settings.iconOptionId(IconSlot.Call), off = !checked),
        tint = tint,
        container = container,
        brand = if (showBrand) brand else null,
        onEdit = { onEdit(IconEditTarget(slot = IconSlot.Call, tickSlot = tickSlot)) },
    )
}

/** Compact card/widget tile opening its own customization dialog. */
@Composable
private fun CardWidgetTile(
    kind: CardKind,
    settings: IslandSettings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val custom = settings.cardCustomization(kind)
    val accent = kind.resolvedAccent(settings, custom)
    val scheme = MaterialTheme.colorScheme
    val icon: ImageVector = when (kind) {
        CardKind.Idle -> slotVectorFor(IconSlot.IdleWeather, settings.iconOptionId(IconSlot.IdleWeather))
        CardKind.Charging -> slotVectorFor(IconSlot.Charging, settings.iconOptionId(IconSlot.Charging))
        CardKind.Call -> slotVectorFor(IconSlot.Call, settings.iconOptionId(IconSlot.Call))
        CardKind.Flashlight -> slotVectorFor(IconSlot.Flashlight, settings.iconOptionId(IconSlot.Flashlight))
        CardKind.Volume -> slotVectorFor(IconSlot.Volume, settings.iconOptionId(IconSlot.Volume))
        CardKind.Notification -> slotVectorFor(IconSlot.Message, settings.iconOptionId(IconSlot.Message))
        CardKind.Navigation -> slotVectorFor(IconSlot.Navigation, settings.iconOptionId(IconSlot.Navigation))
        CardKind.Tailscale -> slotVectorFor(IconSlot.Tailscale, settings.iconOptionId(IconSlot.Tailscale))
        CardKind.Music -> Icons.Rounded.MusicNote
        CardKind.Timer -> Icons.Rounded.Timer
        CardKind.Recording -> Icons.Rounded.Mic
        CardKind.Transfer -> Icons.Rounded.Download
    }
    HomeGlassCard(
        modifier = modifier
            .height(72.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        active = !custom.isDefault,
        tint = accent,
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(17.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = kind.label,
                    style = TextStyle(
                        color = scheme.onSurface,
                        fontSize = 12.sp,
                        lineHeight = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (custom.isDefault) "Personalizar" else "Personalizada",
                    style = TextStyle(
                        color = if (custom.isDefault) scheme.onSurfaceVariant else scheme.primary,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
            }
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "Personalizar ${kind.label}",
                tint = if (custom.isDefault) scheme.onSurfaceVariant.copy(alpha = 0.7f) else scheme.primary,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
private fun DrawerPreviewChip(entry: AppDrawerEntry) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(50),
        color = scheme.surfaceContainerHighest.copy(alpha = 0.82f),
        contentColor = scheme.onSurface,
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val tool = entry.tool
            if (tool != null) {
                Surface(
                    modifier = Modifier.size(22.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = scheme.primaryContainer,
                    contentColor = scheme.onPrimaryContainer,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when (tool) {
                                AppDrawerTool.Flashlight -> Icons.Rounded.FlashlightOn
                                AppDrawerTool.Recorder -> Icons.Rounded.Mic
                                AppDrawerTool.Stopwatch -> Icons.Rounded.Timer
                            },
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            } else {
                AppIconImage(
                    packageName = entry.packageName.orEmpty(),
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(8.dp)),
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = entry.label,
                modifier = Modifier.widthIn(max = 120.dp),
                style = TextStyle(
                    color = scheme.onSurface,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Per-status switches under «Avisos de estado del sistema»: every [SystemStatus] has its own switch
 * and edit button; «Quitar todos / Marcar todos» toggles the whole list at once.
 */
@Composable
private fun StatusPulseCheckList(
    settings: IslandSettings,
    onEditIcon: (IconEditTarget) -> Unit,
    onToggle: (SystemStatus, Boolean) -> Unit,
    onToggleAll: (Boolean) -> Unit,
) {
    val enabledCount = SystemStatus.entries.count { PillPolicy.statusPulseEnabled(it, settings) }
    val allEnabled = enabledCount == SystemStatus.entries.size
    Column(Modifier.padding(bottom = 4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Elige qué avisos quieres ver ($enabledCount/${SystemStatus.entries.size})",
                modifier = Modifier.weight(1f),
                style = TextStyle(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp,
                ),
            )
            TextButton(
                onClick = { onToggleAll(!allEnabled) },
                modifier = Modifier.height(32.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            ) {
                Text(
                    text = if (allEnabled) "Quitar todos" else "Marcar todos",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        SystemStatus.entries.forEachIndexed { index, statusPulse ->
            if (index > 0) HomeRowDivider()
            StatusPulseSwitchRow(
                status = statusPulse,
                checked = statusPulse.name !in settings.disabledStatusPulses,
                settings = settings,
                onCheckedChange = { value -> onToggle(statusPulse, value) },
                onEditIcon = { onEditIcon(IconEditTarget(slot = statusPulse.iconSlot, tickSlot = statusPulse.tickSlot)) },
            )
        }
    }
}

/** One status pulse row: its own glyph, name, independent edit button and switch. */
@Composable
private fun StatusPulseSwitchRow(
    status: SystemStatus,
    checked: Boolean,
    settings: IslandSettings,
    onCheckedChange: (Boolean) -> Unit,
    onEditIcon: () -> Unit,
) {
    val slot = status.iconSlot
    val custom = settings.iconColorOption(slot).argb?.let { Color(it) }
    val icon = slotVectorFor(slot, settings.iconOptionId(slot), off = !checked)
    val tint = when {
        custom != null -> if (checked) custom else custom.copy(alpha = 0.58f)
        checked -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val container = when {
        custom != null -> custom.copy(alpha = if (checked) 0.20f else 0.10f)
        checked -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.07f)
    }
    FeatureRow(
        icon = icon,
        title = status.label,
        subtitle = "",
        checked = checked,
        onCheckedChange = onCheckedChange,
        bubbleIcon = icon,
        tint = tint,
        container = container,
        onEdit = onEditIcon,
    )
}

@Composable
private fun StatusPill(label: String, ok: Boolean) {
    val container = if (ok) IslandColors.Mint.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.07f)
    val content = if (ok) IslandColors.MintBright else Color.White.copy(alpha = 0.62f)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(container)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(content),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = TextStyle(color = content, fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
            maxLines = 1,
        )
    }
}
