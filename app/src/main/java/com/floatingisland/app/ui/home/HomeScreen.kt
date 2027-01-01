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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import com.floatingisland.app.i18n.Text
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalLifecycleOwner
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
import com.floatingisland.app.data.EntranceEffect
import com.floatingisland.app.data.IdleWidgetStyle
import com.floatingisland.app.data.IconEditTarget
import com.floatingisland.app.data.IconSlot
import com.floatingisland.app.data.IslandSettings
import com.floatingisland.app.data.OverlayEngine
import com.floatingisland.app.data.PillStyle
import com.floatingisland.app.data.iconColorOption
import com.floatingisland.app.data.iconOptionId
import com.floatingisland.app.events.PillPolicy
import com.floatingisland.app.events.SystemStatus
import com.floatingisland.app.events.iconSlot
import com.floatingisland.app.events.label
import com.floatingisland.app.events.tickSlot
import com.floatingisland.app.onboarding.OnboardingStore
import com.floatingisland.app.onboarding.rememberPermissionChecklist
import com.floatingisland.app.overlay.OverlayState
import com.floatingisland.app.ui.island.EntranceEffectPreview
import com.floatingisland.app.ui.island.BrandGlyph
import com.floatingisland.app.ui.island.brandDrawable
import com.floatingisland.app.ui.island.brandTint
import com.floatingisland.app.ui.island.entranceEffectDescription
import com.floatingisland.app.ui.island.PillStylePreview
import com.floatingisland.app.ui.island.slotVectorFor
import com.floatingisland.app.ui.onboarding.OnboardingDialog
import com.floatingisland.app.ui.AppIconImage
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
 * Normal home page shown when the app opens. It centralises the overlay status, the switches for which
 * real pills/alerts the island may show, the appearance settings and the entry to the demo/test screen.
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF111321), Color(0xFF151426), Color(0xFF0A0912))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp),
        ) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                com.floatingisland.app.ui.brand.LumaMark(size = 48.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Luma",
                        style = TextStyle(
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 25.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp,
                        ),
                    )
                    Text(
                        text = "Tu isla dinámica sobre cualquier app",
                        style = TextStyle(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            HomeCard {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (overlayActive) IslandColors.MintBright else Color.White.copy(alpha = 0.28f)),
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (overlayActive) "Isla flotante activa" else "Isla flotante detenida",
                                style = TextStyle(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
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
                                    fontWeight = FontWeight.Medium,
                                ),
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill("Accesibilidad", accessibilityEnabled)
                        StatusPill("Notificaciones", status.notificationListenerConnected || status.notificationAccess)
                    }
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = onToggleOverlay,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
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
                    TextButton(
                        onClick = { showOnboarding = true },
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Checklist,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Revisar permisos · ${permissions.checklist.doneCount} de ${permissions.checklist.requiredCount}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = { showAppearance = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(50),
            ) {
                Icon(imageVector = Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
                Text("Apariencia, cámara y overlay", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
            Spacer(Modifier.height(4.dp))

            SectionTitle("Píldoras y avisos")
            Text(
                text = "Activa solo lo que quieras ver, agrupado por su naturaleza. Toca el icono redondo de cada fila para cambiar su dibujo, su color y el tic derecho (dibujo, cuadro y color) de los avisos. Prioridad: Llamada › Tailscale conectado › Carga › Linterna › Volumen › Música › Notificaciones › Idle. La llamada, la carga, la linterna, la música y Tailscale conectado son principales y permanecen; el volumen y las notificaciones toman el frente un momento y devuelven el turno.",
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 8.dp),
                style = TextStyle(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )

            PillGroup(
                title = "Carga y batería",
                subtitle = "Todo lo relacionado con la batería y el cargador",
            ) {
                FeatureSwitchRow(
                    icon = Icons.Rounded.Bolt,
                    title = "Píldora de carga",
                    subtitle = "Rayo, porcentaje y anillo verde mientras el móvil está enchufado",
                    checked = settings.pillChargingEnabled,
                    onCheckedChange = { value -> update { it.copy(pillChargingEnabled = value) } },
                    settings = settings,
                    slot = IconSlot.Charging,
                    tickSlot = TickSlot.Charging,
                    onEdit = { iconEditTarget = it },
                )
                RowDivider()
                FeatureSwitchRow(
                    icon = Icons.Rounded.BatteryFull,
                    title = "Aviso de carga completa",
                    subtitle = "Pulso al alcanzar el 100 % de carga",
                    checked = settings.alertFullChargeEnabled,
                    onCheckedChange = { value -> update { it.copy(alertFullChargeEnabled = value) } },
                    settings = settings,
                    tickSlot = TickSlot.FullCharge,
                    onEdit = { iconEditTarget = it },
                )
                RowDivider()
                FeatureSwitchRow(
                    icon = Icons.Rounded.BatteryAlert,
                    title = "Aviso de batería baja",
                    subtitle = "Pulso al bajar del 15 % de batería",
                    checked = settings.alertLowBatteryEnabled,
                    onCheckedChange = { value -> update { it.copy(alertLowBatteryEnabled = value) } },
                    settings = settings,
                    slot = IconSlot.LowBattery,
                    tickSlot = TickSlot.LowBattery,
                    onEdit = { iconEditTarget = it },
                )
            }

            PillGroup(
                title = "Isla y reposo",
                subtitle = "Qué hace Luma cuando no hay ningún evento activo",
            ) {
                FeatureSwitchRow(
                    icon = Icons.Rounded.Visibility,
                    title = "Píldora en reposo (Idle)",
                    subtitle = "Reloj y batería sin eventos. Desactivada: se oculta.",
                    checked = settings.idlePillEnabled,
                    onCheckedChange = { value -> update { it.copy(idlePillEnabled = value) } },
                    settings = settings,
                    slot = IconSlot.IdleWeather,
                    onEdit = { iconEditTarget = it },
                )
                if (settings.idlePillEnabled) {
                    RowDivider()
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(
                            text = "Widgets Idle simultáneos",
                            style = TextStyle(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                        Text(
                            text = "Añade widgets de reloj y tiempo además del principal; se recorren deslizando o desde la pila",
                            style = TextStyle(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                        Spacer(Modifier.height(6.dp))
                        ChoiceCarousel {
                            listOf(
                                IdleWidgetStyle.Clock to "Reloj",
                                IdleWidgetStyle.Weather to "Tiempo",
                            ).forEach { (style, label) ->
                                val selected = style in settings.extraIdleStyles
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        update { current ->
                                            val next = current.extraIdleStyles.toMutableSet()
                                            if (selected) next.remove(style) else next.add(style)
                                            current.copy(idleExtraWidgets = next.map { it.name }.toSet())
                                        }
                                    },
                                    label = { Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Medium) },
                                )
                            }
                        }
                    }
                }
            }

            PillGroup(
                title = "Orden libre de píldoras",
                subtitle = "Define qué píldora tiene prioridad sobre cuál; por defecto se mantiene el orden recomendado",
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { showPillOrder = true },
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp),
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Editar orden", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                        if (settings.hasCustomPillOrder) {
                            TextButton(onClick = { update { it.copy(pillOrder = emptyList()) } }) {
                                Text("Restablecer orden", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            val drawerEntries = remember(context, settings.appDrawerEntries) {
                AppDrawerRepository.entriesForSelection(context, settings.appDrawerEntries)
            }
            PillGroup(
                title = "Cajón de apps",
                subtitle = "Mantén pulsada la píldora para abrir tus apps y herramientas favoritas (hasta 8)",
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { showAppDrawerPicker = true },
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp),
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Apps,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Elegir apps y herramientas", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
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

            PillGroup(
                title = "Mensajería",
                subtitle = "Mensajes de chat con remitente, vista previa y respuesta inline",
            ) {
                FeatureSwitchRow(
                    icon = Icons.Rounded.ChatBubble,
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
                RowDivider()
                FeatureSwitchRow(
                    icon = Icons.Rounded.ChatBubble,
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
                RowDivider()
                FeatureSwitchRow(
                    icon = Icons.Rounded.ChatBubble,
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
                RowDivider()
                FeatureSwitchRow(
                    icon = Icons.Rounded.ChatBubble,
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

            PillGroup(
                title = "Redes sociales",
                subtitle = "Notificaciones y mensajes de tus redes sociales con su icono y color",
            ) {
                FeatureSwitchRow(
                    icon = Icons.Rounded.ChatBubble,
                    title = "Notificaciones de X",
                    subtitle = "Mensajes directos, menciones y avisos de X (Twitter) con respuesta inline si la app la ofrece",
                    checked = settings.xNotificationsEnabled,
                    onCheckedChange = { value -> update { it.copy(xNotificationsEnabled = value) } },
                    settings = settings,
                    slot = IconSlot.Message,
                    tickSlot = TickSlot.XNotifications,
                    brand = ChatBrand.X,
                    onEdit = { iconEditTarget = it },
                )
                RowDivider()
                FeatureSwitchRow(
                    icon = Icons.Rounded.ChatBubble,
                    title = "Notificaciones de Instagram",
                    subtitle = "Mensajes directos, me gusta, comentarios y seguidores de Instagram",
                    checked = settings.instagramNotificationsEnabled,
                    onCheckedChange = { value -> update { it.copy(instagramNotificationsEnabled = value) } },
                    settings = settings,
                    slot = IconSlot.Message,
                    tickSlot = TickSlot.InstagramNotifications,
                    brand = ChatBrand.Instagram,
                    onEdit = { iconEditTarget = it },
                )
                RowDivider()
                FeatureSwitchRow(
                    icon = Icons.Rounded.ChatBubble,
                    title = "Notificaciones de Threads",
                    subtitle = "Mensajes directos, respuestas y menciones de Threads",
                    checked = settings.threadsNotificationsEnabled,
                    onCheckedChange = { value -> update { it.copy(threadsNotificationsEnabled = value) } },
                    settings = settings,
                    slot = IconSlot.Message,
                    tickSlot = TickSlot.ThreadsNotifications,
                    brand = ChatBrand.Threads,
                    onEdit = { iconEditTarget = it },
                )
                RowDivider()
                FeatureSwitchRow(
                    icon = Icons.Rounded.ChatBubble,
                    title = "Notificaciones de Facebook",
                    subtitle = "Comentarios, menciones, mensajes y avisos de Facebook",
                    checked = settings.facebookNotificationsEnabled,
                    onCheckedChange = { value -> update { it.copy(facebookNotificationsEnabled = value) } },
                    settings = settings,
                    slot = IconSlot.Message,
                    tickSlot = TickSlot.FacebookNotifications,
                    brand = ChatBrand.Facebook,
                    onEdit = { iconEditTarget = it },
                )
                RowDivider()
                FeatureSwitchRow(
                    icon = Icons.Rounded.ChatBubble,
                    title = "Notificaciones de TikTok",
                    subtitle = "Me gusta, comentarios, seguidores y mensajes de TikTok",
                    checked = settings.tiktokNotificationsEnabled,
                    onCheckedChange = { value -> update { it.copy(tiktokNotificationsEnabled = value) } },
                    settings = settings,
                    slot = IconSlot.Message,
                    tickSlot = TickSlot.TikTokNotifications,
                    brand = ChatBrand.TikTok,
                    onEdit = { iconEditTarget = it },
                )
                RowDivider()
                FeatureSwitchRow(
                    icon = Icons.Rounded.ChatBubble,
                    title = "Notificaciones de LinkedIn",
                    subtitle = "Mensajes, invitaciones, menciones y avisos de LinkedIn",
                    checked = settings.linkedinNotificationsEnabled,
                    onCheckedChange = { value -> update { it.copy(linkedinNotificationsEnabled = value) } },
                    settings = settings,
                    slot = IconSlot.Message,
                    tickSlot = TickSlot.LinkedInNotifications,
                    brand = ChatBrand.LinkedIn,
                    onEdit = { iconEditTarget = it },
                )
                RowDivider()
                FeatureSwitchRow(
                    icon = Icons.Rounded.ChatBubble,
                    title = "Notificaciones de Reddit",
                    subtitle = "Respuestas, menciones, mensajes y avisos de Reddit",
                    checked = settings.redditNotificationsEnabled,
                    onCheckedChange = { value -> update { it.copy(redditNotificationsEnabled = value) } },
                    settings = settings,
                    slot = IconSlot.Message,
                    tickSlot = TickSlot.RedditNotifications,
                    brand = ChatBrand.Reddit,
                    onEdit = { iconEditTarget = it },
                )
                RowDivider()
                FeatureSwitchRow(
                    icon = Icons.Rounded.ChatBubble,
                    title = "Notificaciones de Pinterest",
                    subtitle = "Notificaciones y mensajes de Pinterest",
                    checked = settings.pinterestNotificationsEnabled,
                    onCheckedChange = { value -> update { it.copy(pinterestNotificationsEnabled = value) } },
                    settings = settings,
                    slot = IconSlot.Message,
                    tickSlot = TickSlot.PinterestNotifications,
                    brand = ChatBrand.Pinterest,
                    onEdit = { iconEditTarget = it },
                )
                RowDivider()
                FeatureSwitchRow(
                    icon = Icons.Rounded.ChatBubble,
                    title = "Notificaciones de Bluesky",
                    subtitle = "Menciones, respuestas, me gusta y mensajes de Bluesky",
                    checked = settings.blueskyNotificationsEnabled,
                    onCheckedChange = { value -> update { it.copy(blueskyNotificationsEnabled = value) } },
                    settings = settings,
                    slot = IconSlot.Message,
                    tickSlot = TickSlot.BlueskyNotifications,
                    brand = ChatBrand.Bluesky,
                    onEdit = { iconEditTarget = it },
                )
                RowDivider()
                FeatureSwitchRow(
                    icon = Icons.Rounded.ChatBubble,
                    title = "Notificaciones de Mastodon",
                    subtitle = "Menciones, respuestas, mensajes directos y avisos del cliente oficial de Mastodon",
                    checked = settings.mastodonNotificationsEnabled,
                    onCheckedChange = { value -> update { it.copy(mastodonNotificationsEnabled = value) } },
                    settings = settings,
                    slot = IconSlot.Message,
                    tickSlot = TickSlot.MastodonNotifications,
                    brand = ChatBrand.Mastodon,
                    onEdit = { iconEditTarget = it },
                )
            }

            PillGroup(
                title = "Llamadas y notificaciones",
                subtitle = "Llamadas del teléfono y VoIP, notificaciones de apps, navegador y navegación",
            ) {
                FeatureSwitchRow(
                    icon = Icons.Rounded.Call,
                    title = "Llamadas",
                    subtitle = "Principal · telefonillo y tiempo; al ampliar: responder, colgar o silenciar",
                    checked = settings.pillCallsEnabled,
                    onCheckedChange = { value -> update { it.copy(pillCallsEnabled = value) } },
                    settings = settings,
                    slot = IconSlot.Call,
                    tickSlot = TickSlot.Calls,
                    onEdit = { iconEditTarget = it },
                )
                RowDivider()
                FeatureSwitchRow(
                    icon = Icons.Rounded.Call,
                    title = "Llamadas de WhatsApp",
                    subtitle = "Píldora de llamada con Responder / Colgar / Silenciar (voz o vídeo)",
                    checked = settings.whatsappCallsEnabled,
                    onCheckedChange = { value -> update { it.copy(whatsappCallsEnabled = value) } },
                    settings = settings,
                    slot = IconSlot.Call,
                    tickSlot = TickSlot.WhatsAppCalls,
                    brand = ChatBrand.WhatsApp,
                    onEdit = { iconEditTarget = it },
                )
                RowDivider()
                FeatureSwitchRow(
                    icon = Icons.Rounded.Call,
                    title = "Llamadas de Telegram",
                    subtitle = "Píldora de llamada con Responder / Colgar / Silenciar (voz o vídeo)",
                    checked = settings.telegramCallsEnabled,
                    onCheckedChange = { value -> update { it.copy(telegramCallsEnabled = value) } },
                    settings = settings,
                    slot = IconSlot.Call,
                    tickSlot = TickSlot.TelegramCalls,
                    brand = ChatBrand.Telegram,
                    onEdit = { iconEditTarget = it },
                )
                RowDivider()
                FeatureSwitchRow(
                    icon = Icons.Rounded.Call,
                    title = "Llamadas de Signal",
                    subtitle = "Píldora de llamada con Responder / Colgar / Silenciar (voz o vídeo)",
                    checked = settings.signalCallsEnabled,
                    onCheckedChange = { value -> update { it.copy(signalCallsEnabled = value) } },
                    settings = settings,
                    slot = IconSlot.Call,
                    tickSlot = TickSlot.SignalCalls,
                    brand = ChatBrand.Signal,
                    onEdit = { iconEditTarget = it },
                )
                RowDivider()
                FeatureSwitchRow(
                    icon = Icons.Rounded.Call,
                    title = "Llamadas de Discord",
                    subtitle = "Píldora de llamada con Responder / Colgar / Silenciar (voz o vídeo)",
                    checked = settings.discordCallsEnabled,
                    onCheckedChange = { value -> update { it.copy(discordCallsEnabled = value) } },
                    settings = settings,
                    slot = IconSlot.Call,
                    tickSlot = TickSlot.DiscordCalls,
                    brand = ChatBrand.Discord,
                    onEdit = { iconEditTarget = it },
                )
                RowDivider()
                FeatureSwitchRow(
                    icon = Icons.Rounded.Notifications,
                    title = "Notificaciones",
                    subtitle = "Mensajes con acciones directas y respuesta inline",
                    checked = settings.pillNotificationsEnabled,
                    onCheckedChange = { value -> update { it.copy(pillNotificationsEnabled = value) } },
                    settings = settings,
                    slot = IconSlot.Message,
                    tickSlot = TickSlot.Notifications,
                    onEdit = { iconEditTarget = it },
                )
                RowDivider()
                FeatureSwitchRow(
                    icon = Icons.Rounded.Public,
                    title = "Navegador",
                    subtitle = "Muestra notificaciones de Chrome, Firefox, Edge…",
                    checked = settings.pillBrowserEnabled,
                    onCheckedChange = { value -> update { it.copy(pillBrowserEnabled = value) } },
                    settings = settings,
                    slot = IconSlot.Message,
                    tickSlot = TickSlot.Browser,
                    onEdit = { iconEditTarget = it },
                )
                RowDivider()
                FeatureSwitchRow(
                    icon = Icons.Rounded.TurnRight,
                    title = "Navegación",
                    subtitle = "Notificaciones de Google Maps, Waze y GPS con sus acciones",
                    checked = settings.pillNavigationEnabled,
                    onCheckedChange = { value -> update { it.copy(pillNavigationEnabled = value) } },
                    settings = settings,
                    slot = IconSlot.Navigation,
                    tickSlot = TickSlot.Navigation,
                    onEdit = { iconEditTarget = it },
                )
            }

            PillGroup(
                title = "Reglas de notificación",
                subtitle = "No molestar, cooldown por app y tiempo visible de las notificaciones",
            ) {
                FeatureSwitchRow(
                    icon = Icons.Rounded.DoNotDisturbOn,
                    title = "Respetar No molestar",
                    subtitle = "No muestra píldoras de notificaciones mientras No molestar está activo; llamadas y carga siguen",
                    checked = settings.respectDndEnabled,
                    onCheckedChange = { value -> update { it.copy(respectDndEnabled = value) } },
                )
                RowDivider()
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(
                        text = "Cooldown por app",
                        style = TextStyle(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                    Text(
                        text = "Limita cuántas veces se anuncia una misma app seguidas",
                        style = TextStyle(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                    Spacer(Modifier.height(6.dp))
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
                RowDivider()
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(
                        text = "Tiempo visible de las notificaciones",
                        style = TextStyle(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                    Text(
                        text = "Cuánto permanece una píldora de notificación antes de volver a la anterior",
                        style = TextStyle(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                    Spacer(Modifier.height(6.dp))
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

            PillGroup(
                title = "Música, linterna y volumen",
                subtitle = "Reproductor y controles rápidos del sistema",
            ) {
                FeatureSwitchRow(
                    icon = Icons.Rounded.MusicNote,
                    title = "Reproductor (música y vídeo)",
                    subtitle = "Canción o vídeo activos (YouTube, Flow…) con play/pausa, anterior/siguiente, avanzar y aleatorio",
                    checked = settings.pillMediaEnabled,
                    onCheckedChange = { value -> update { it.copy(pillMediaEnabled = value) } },
                )
                RowDivider()
                FeatureSwitchRow(
                    icon = Icons.Rounded.FlashlightOn,
                    title = "Linterna",
                    subtitle = "Píldora y tarjeta con interruptor real y brillo",
                    checked = settings.pillFlashlightEnabled,
                    onCheckedChange = { value -> update { it.copy(pillFlashlightEnabled = value) } },
                    settings = settings,
                    slot = IconSlot.Flashlight,
                    onEdit = { iconEditTarget = it },
                )
                RowDivider()
                FeatureSwitchRow(
                    icon = Icons.Rounded.VolumeUp,
                    title = "Volumen",
                    subtitle = "HUD del volumen real del sistema",
                    checked = settings.pillVolumeEnabled,
                    onCheckedChange = { value -> update { it.copy(pillVolumeEnabled = value) } },
                    settings = settings,
                    slot = IconSlot.Volume,
                    onEdit = { iconEditTarget = it },
                )
            }

            PillGroup(
                title = "Red y tiempo",
                subtitle = "VPN de Tailscale y tarjeta del tiempo del teléfono",
            ) {
                FeatureSwitchRow(
                    icon = Icons.Rounded.Lock,
                    title = "Tailscale",
                    subtitle = "Píldora fija para conectar y desconectar Tailscale con un toque (requiere la app Tailscale instalada)",
                    checked = settings.tailscalePillEnabled,
                    onCheckedChange = { value -> update { it.copy(tailscalePillEnabled = value) } },
                    settings = settings,
                    slot = IconSlot.Tailscale,
                    onEdit = { iconEditTarget = it },
                )
                RowDivider()
                FeatureSwitchRow(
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

            PillGroup(
                title = "Bloqueo y pantalla",
                subtitle = "Candado al bloquear y desbloquear, y avisos de estado del sistema",
            ) {
                FeatureSwitchRow(
                    icon = Icons.Rounded.Lock,
                    title = "Bloqueo / desbloqueo",
                    subtitle = "Pulso con candado animado (se cierra al bloquear y se abre, al revés, al desbloquear) y tic, también en la pantalla de bloqueo",
                    checked = settings.lockPillsEnabled,
                    onCheckedChange = { value -> update { it.copy(lockPillsEnabled = value) } },
                    settings = settings,
                    slot = IconSlot.LockPulse,
                    tickSlot = TickSlot.LockPulse,
                    onEdit = { iconEditTarget = it },
                )
                RowDivider()
                FeatureSwitchRow(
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
                        onToggle = { status, checked ->
                            update { current ->
                                current.copy(
                                    disabledStatusPulses = if (checked) {
                                        current.disabledStatusPulses - status.name
                                    } else {
                                        current.disabledStatusPulses + status.name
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

            SectionTitle("Animación de entrada")
            Text(
                text = "Efecto por defecto que rodea a la píldora cuando entra un aviso o se abre una tarjeta. " +
                    "Cada píldora puede elegir su propia animación de entrada y su color en su panel de " +
                    "personalización; el tic y el morph siguen funcionando igual.",
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 8.dp),
                style = TextStyle(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )
            HomeCard {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    // Live preview of the selected effect, right above the chips.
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
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                }
            }

            SectionTitle("Estilo de la píldora")
            Text(
                text = "Elige la cápsula negra de siempre o la versión Liquid Glass: cristal translúcido con " +
                    "cáusticas de color, brillo líquido y borde luminoso. Se aplica al instante a la píldora, " +
                    "a los avisos y a las tarjetas de la isla real.",
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 8.dp),
                style = TextStyle(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )
            HomeCard {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    // Live preview over a colourful backdrop: shows translucency, caustics and rim light.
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
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                }
            }

            SectionTitle("Pruebas")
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
                    .padding(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Abrir pantalla de pruebas",
                            style = TextStyle(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                        Text(
                            text = "Demo, Lab y Live: prueba todas las píldoras, animaciones y fuentes reales",
                            style = TextStyle(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.5.sp,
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

            Spacer(Modifier.height(18.dp))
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
 * Per-status switches under «Avisos de estado del sistema»: every [SystemStatus] (Wi‑Fi, auriculares,
 * Bluetooth, modo avión, No molestar, ubicación/GPS, USB, punto de acceso, NFC, ahorro de batería, modo
 * silencio, modo vibración y datos móviles) has its own switch with the same look as the other feature
 * switches (icon bubble on the left, name, Material 3 Switch on the right). On = the status shows a pulse
 * in the pill; off names live in [IslandSettings.disabledStatusPulses]. «Quitar todos / Marcar todos»
 * toggles the whole list at once. The icon is the status's own glyph, respecting the icon editor choice.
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
        SystemStatus.entries.forEachIndexed { index, status ->
            if (index > 0) RowDivider()
            StatusPulseSwitchRow(
                status = status,
                checked = status.name !in settings.disabledStatusPulses,
                settings = settings,
                onCheckedChange = { value -> onToggle(status, value) },
                onEditIcon = { onEditIcon(IconEditTarget(slot = status.iconSlot, tickSlot = status.tickSlot)) },
            )
        }
    }
}

/**
 * One status pulse in the list: the same icon bubble + name + Switch layout as [FeatureSwitchRow].
 * Tapping the icon bubble opens this status's icon + tick editor; tapping the rest of the row toggles.
 */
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EditableIconBubble(
            icon = icon,
            tint = when {
                custom != null -> if (checked) custom else custom.copy(alpha = 0.58f)
                checked -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            container = when {
                custom != null -> custom.copy(alpha = if (checked) 0.20f else 0.10f)
                checked -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.07f)
            },
            onClick = onEditIcon,
            editDescription = "Personalizar icono de ${status.label} y tic",
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = status.label,
            modifier = Modifier.weight(1f),
            style = TextStyle(
                color = if (checked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            maxLines = 1,
        )
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/** One group of pill / alert switches that share a nature (battery, messaging, calls…). */
@Composable
private fun PillGroup(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit,
) {
    Column(Modifier.padding(bottom = 12.dp)) {
        Text(
            text = title.uppercase(),
            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
            style = TextStyle(
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.7.sp,
            ),
        )
        Text(
            text = subtitle,
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 7.dp),
            style = TextStyle(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            ),
        )
        HomeCard {
            Column(Modifier.padding(vertical = 4.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun HomeCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        tonalElevation = 0.dp,
        content = content,
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp, start = 4.dp),
        style = TextStyle(
            color = MaterialTheme.colorScheme.primary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.9.sp,
        ),
    )
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 58.dp, end = 12.dp),
        thickness = 1.dp,
        color = Color.White.copy(alpha = 0.06f),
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
                .background(content)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = TextStyle(color = content, fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
            maxLines = 1,
        )
    }
}

/**
 * Shared leading icon bubble of a Home switch row. When [onClick] is set it carries a small pencil badge
 * and opens the inline icon/tick editor for that row; otherwise it is a plain decorative bubble.
 */
@Composable
private fun EditableIconBubble(
    icon: ImageVector,
    tint: Color,
    container: Color,
    onClick: (() -> Unit)? = null,
    editDescription: String = "",
    brand: ChatBrand? = null,
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(container)
            .then(
                if (onClick != null) {
                    Modifier
                        .clickable(role = Role.Button, onClick = onClick)
                        .semantics { contentDescription = editDescription }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (brand == ChatBrand.WhatsApp) {
            // Solid circular WhatsApp app icon (green circle + white glyph) framed by the row bubble.
            BrandGlyph(
                brand = brand,
                size = 24.dp,
                tint = tint,
                contentDescription = null,
            )
        } else if (brand != null) {
            Icon(
                painter = painterResource(brandDrawable(brand)),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(19.dp),
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
        }
        if (onClick != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(9.dp),
                )
            }
        }
    }
}

@Composable
private fun FeatureSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    settings: IslandSettings = IslandSettings.DEFAULTS,
    slot: IconSlot? = null,
    tickSlot: TickSlot? = null,
    brand: ChatBrand? = null,
    onEdit: ((IconEditTarget) -> Unit)? = null,
) {
    val editable = onEdit != null && (slot != null || tickSlot != null)
    val custom = slot?.let { settings.iconColorOption(it).argb?.let { argb -> Color(argb) } }
    val bubbleIcon = if (slot != null) slotVectorFor(slot, settings.iconOptionId(slot), off = !checked) else icon
    val showBrand = brand != null && (slot == null || settings.iconOptionId(slot) == slot.defaultOption)
    val bubbleBrand = if (showBrand) brand else null
    val bubbleTint = when {
        custom != null -> if (checked) custom else custom.copy(alpha = 0.58f)
        showBrand && brand != null -> if (checked) brandTint(brand) else brandTint(brand).copy(alpha = 0.55f)
        checked -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val bubbleContainer = when {
        // The WhatsApp circular icon already paints its own filled circle.
        showBrand && brand == ChatBrand.WhatsApp -> Color.Transparent
        custom != null -> custom.copy(alpha = if (checked) 0.20f else 0.10f)
        checked -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.07f)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EditableIconBubble(
            icon = bubbleIcon,
            tint = bubbleTint,
            container = bubbleContainer,
            onClick = if (editable) ({ onEdit?.invoke(IconEditTarget(slot = slot, tickSlot = tickSlot)) }) else null,
            editDescription = if (slot != null) {
                "Personalizar icono de $title" + if (tickSlot != null) " y tic" else ""
            } else {
                "Personalizar tic derecho de $title"
            },
            brand = bubbleBrand,
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = TextStyle(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                maxLines = 1,
            )
            Text(
                text = subtitle,
                style = TextStyle(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 2,
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
