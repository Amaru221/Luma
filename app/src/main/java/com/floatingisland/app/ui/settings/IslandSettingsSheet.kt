package com.floatingisland.app.ui.settings

import android.os.Build
import android.view.WindowInsets
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import com.floatingisland.app.i18n.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.floatingisland.app.data.AccentPalette
import com.floatingisland.app.data.IconEditTarget
import com.floatingisland.app.data.IconSlot
import com.floatingisland.app.data.IdleWidgetStyle
import com.floatingisland.app.data.IslandSettings
import com.floatingisland.app.data.OverlayEngine
import com.floatingisland.app.data.PillStyle
import com.floatingisland.app.data.animationSpeedLabel
import com.floatingisland.app.data.cameraHoleActive
import com.floatingisland.app.data.isDefaultPosition
import com.floatingisland.app.data.isPillSizeCustomized
import com.floatingisland.app.data.isSlotCustomized
import com.floatingisland.app.data.isTickCustomized
import com.floatingisland.app.data.nudgeIslandPosition
import com.floatingisland.app.data.resetIslandPosition
import com.floatingisland.app.data.resetPillSize
import com.floatingisland.app.overlay.OverlayState
import com.floatingisland.app.ui.island.PillStylePreview
import com.floatingisland.core.model.IdleItem
import com.floatingisland.core.motion.IslandDimens
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Material 3 bottom sheet with live settings. Every change is applied immediately through [onUpdate]
 * (which updates the in-memory StateFlow and persists to DataStore). Components here are stock Material 3
 * (Switch, Slider, FilterChip, Button, ModalBottomSheet) so Material You dynamic colour and the selected
 * accent palette are visible right inside the sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslandSettingsSheet(
    settings: IslandSettings,
    onUpdate: ((IslandSettings) -> IslandSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    val dynamicAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val context = LocalContext.current
    val accessibilityConnected = OverlayState.accessibilityRunning.collectAsState().value
    val systemOverlayRunning by OverlayState.running.collectAsState()
    val accessibilityEnabled = accessibilityConnected || OverlayState.isAccessibilityEnabled(context)
    val liveHolePreviewAvailable = accessibilityConnected || systemOverlayRunning
    var showResetDialog by remember { mutableStateOf(false) }
    var showOtherIcons by remember { mutableStateOf(false) }
    // navigationBarsPadding() reported 0 inside this fullscreen Dialog on Android 16 phones in gesture
    // navigation, cutting the last "Listo" button behind the gesture bar. Read the real physical inset
    // from WindowMetrics and reserve it as scrollable content padding so the last button always clears it.
    val dialogBottomInsetDp = remember(context) { windowBottomInsetDp(context) }
    // Even when the window API reports 0 (gesture navigation on some OEM skins), always leave a
    // comfortable bottom band so the last "Listo" button can scroll fully above the gesture pill.
    val sheetBottomPaddingDp = maxOf(64f, 18f + dialogBottomInsetDp)
    val iconCustomCount = IconSlot.entries.count { settings.isSlotCustomized(it) } +
        settings.tickStyles.size + (if (settings.isTickCustomized()) 1 else 0)

    // While this sheet is open the running overlay pins the real compact pill at the top of the display
    // (over the real status bar and camera cutout), so the camera-hole sliders are calibrated against
    // the actual pill and not against a picture inside the sheet. It hides when the sheet closes.
    DisposableEffect(Unit) {
        OverlayState.setHolePreviewVisible(true)
        onDispose { OverlayState.setHolePreviewVisible(false) }
    }

    // Custom full-height sheet instead of ModalBottomSheet: its swipe-to-dismiss used to compete with
    // the inner scroll and closed the sheet when reaching the bottom and dragging/scroll back up.
    // Here only the scrim, the close button, "Listo" or Back close it; scrolling never does.
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        // Force the dialog window to full screen so the sheet never gets shortened at the top and the
        // bottom buttons ("Restablecer valores" / "Listo") always remain reachable by scrolling.
        val dialogView = LocalView.current
        SideEffect {
            val window = (dialogView.parent as? DialogWindowProvider)?.window
            window?.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
            window?.setDimAmount(0f)
        }
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { },
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 2.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp)
                            // Reserve the band of the live camera-hole preview pill pinned at the top of
                            // the screen so the title and close button are never covered by it.
                            .padding(top = 28.dp, bottom = sheetBottomPaddingDp.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Ajustes de la isla",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 21.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Se aplica al instante · guardado con DataStore",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cerrar ajustes",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Camera hole first: it is the most device-specific calibration and now shows the capsule
            // as it will really appear at the top of the screen, updating live with the sliders.
            SettingsSection("Hueco de cámara")
            SettingsLabel(
                title = "Ajuste a la cámara frontal",
                subtitle = "Alinea el hueco con la cámara frontal de tu móvil. En la píldora de arriba el hueco se marca en rojo con un aro blanco para ver exactamente lo que ocupa: subir el alto también hace más alta la cápsula.",
            )
            CameraHoleLiveStatus(
                available = liveHolePreviewAvailable,
                onEnable = { OverlayState.openAccessibilitySettings(context) },
            )
            SettingsSwitchRow(
                title = "Rodear el hueco de la cámara",
                subtitle = "Alas para música, batería, mensajes… y contenido de las tarjetas debajo del hueco",
                checked = settings.cameraHoleEnabled,
                enabled = true,
                onCheckedChange = { value -> onUpdate { it.copy(cameraHoleEnabled = value) } },
            )
            SettingsSliderRow(
                title = "Ancho del hueco",
                valueLabel = formatHoleDp(settings.normalizedCameraHoleWidthDp),
                value = settings.normalizedCameraHoleWidthDp,
                valueRange = IslandSettings.CAMERA_HOLE_MIN_DP..IslandSettings.CAMERA_HOLE_MAX_WIDTH_DP,
                onValueChange = { value ->
                    onUpdate { it.copy(cameraHoleWidthDp = snapHalfDp(value), cameraHoleEnabled = true) }
                },
            )
            SettingsSliderRow(
                title = "Alto del hueco",
                valueLabel = formatHoleDp(settings.normalizedCameraHoleHeightDp),
                value = settings.normalizedCameraHoleHeightDp,
                valueRange = IslandSettings.CAMERA_HOLE_MIN_DP..IslandSettings.CAMERA_HOLE_MAX_HEIGHT_DP,
                onValueChange = { value ->
                    onUpdate { it.copy(cameraHoleHeightDp = snapHalfDp(value), cameraHoleEnabled = true) }
                },
            )
            SettingsLabel(
                "Mover la isla",
                "Flechas para situarla a izquierda, derecha, arriba o abajo (paso de %.0f dp). El hueco de cámara se mueve contigo para encajarlo con la cámara de tu dispositivo; «Restablecer» la devuelve arriba al centro."
                    .format(Locale.US, IslandSettings.POSITION_STEP_DP),
            )
            MoveIslandArrows(
                offsetX = settings.normalizedIslandOffsetXDp,
                offsetY = settings.normalizedIslandOffsetYDp,
                canReset = !settings.isDefaultPosition,
                onMove = { dx, dy -> onUpdate { it.nudgeIslandPosition(dx, dy) } },
                onReset = { onUpdate { it.resetIslandPosition() } },
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = when {
                        !settings.cameraHoleEnabled -> "Rodear el hueco de la cámara está desactivado"
                        else -> {
                            val moved = settings.normalizedIslandOffsetXDp != 0f || settings.normalizedIslandOffsetYDp != 0f
                            String.format(
                                Locale.US,
                                "Cápsula de %.0f × %.0f dp · margen de tarjetas %.0f dp" +
                                    if (moved) " · movida (%+.0f, %+.0f) dp" else "",
                                IslandDimens.compactWidthWithHole(IdleItem(), settings.normalizedCameraHoleWidthDp),
                                IslandDimens.compactHeightWithHole(settings.normalizedCameraHoleHeightDp),
                                IslandDimens.cardHoleTopInset(settings.normalizedCameraHoleHeightDp),
                                settings.normalizedIslandOffsetXDp,
                                settings.normalizedIslandOffsetYDp,
                            )
                        }
                    },
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Start,
                )
                val custom = settings.normalizedCameraHoleWidthDp != IslandSettings.CAMERA_HOLE_DEFAULT_DP ||
                    settings.normalizedCameraHoleHeightDp != IslandSettings.CAMERA_HOLE_DEFAULT_DP
                if (custom) {
                    TextButton(
                        onClick = {
                            onUpdate {
                                it.copy(
                                    cameraHoleWidthDp = IslandSettings.CAMERA_HOLE_DEFAULT_DP,
                                    cameraHoleHeightDp = IslandSettings.CAMERA_HOLE_DEFAULT_DP,
                                )
                            }
                        },
                    ) {
                        Text("Restablecer hueco")
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            SettingsSection("Tamaño de la píldora")
            run {
                val holeW = settings.normalizedCameraHoleWidthDp
                val holeH = settings.normalizedCameraHoleHeightDp
                val holeOn = settings.cameraHoleEnabled
                val minW = IslandDimens.pillMinWidth(holeOn, holeW)
                val maxW = IslandDimens.pillMaxWidth()
                val minH = IslandDimens.pillMinHeight(holeOn, holeH)
                val maxH = maxOf(minH, IslandDimens.PILL_HEIGHT_MAX_DP)
                val probe = IdleItem(time = "9:41", batteryPercent = 76)
                val autoW = IslandDimens.pillWidthFor(probe, holeOn, holeW, null)
                val autoH = IslandDimens.pillHeightFor(holeOn, holeH, null)
                val customW = settings.normalizedPillWidthDp
                val customH = settings.normalizedPillHeightDp
                SettingsLabel(
                    "Ancho y alto de la cápsula",
                    "Automático se adapta al hueco y al contenido. En manual, el mínimo (${formatHoleDp(minW)} × ${formatHoleDp(minH)}) evita que se corten los textos y el máximo es ${formatHoleDp(maxW)} × ${formatHoleDp(maxH)}. Solo afecta a la píldora compacta; las tarjetas no cambian.",
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Ancho de la píldora",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (customW == null) "Automático · ${formatHoleDp(autoW)}" else "Manual · ${formatHoleDp(customW)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (customW == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                        )
                    }
                    TextButton(
                        onClick = { onUpdate { it.copy(pillWidthDp = null) } },
                        enabled = customW != null,
                    ) { Text("Automático", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold) }
                }
                Slider(
                    value = (customW ?: autoW.coerceIn(minW, maxW)).coerceIn(minW, maxW),
                    onValueChange = { value -> onUpdate { it.copy(pillWidthDp = snapHalfDp(value)) } },
                    valueRange = minW..maxW,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Alto de la píldora",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (customH == null) "Automático · ${formatHoleDp(autoH)}" else "Manual · ${formatHoleDp(customH)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (customH == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                        )
                    }
                    TextButton(
                        onClick = { onUpdate { it.copy(pillHeightDp = null) } },
                        enabled = customH != null,
                    ) { Text("Automático", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold) }
                }
                Slider(
                    value = (customH ?: autoH.coerceIn(minH, maxH)).coerceIn(minH, maxH),
                    onValueChange = { value -> onUpdate { it.copy(pillHeightDp = snapHalfDp(value)) } },
                    valueRange = minH..maxH,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (settings.isPillSizeCustomized) {
                    TextButton(onClick = { onUpdate { it.resetPillSize() } }) {
                        Text("Restablecer tamaño de la píldora")
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            SettingsSection("Apariencia")
            SettingsSwitchRow(
                title = "Color dinámico",
                subtitle = if (dynamicAvailable) "Paleta Material You de tu fondo de pantalla" else "Requiere Android 12 o superior",
                checked = settings.dynamicColor && dynamicAvailable,
                enabled = dynamicAvailable,
                onCheckedChange = { value -> onUpdate { it.copy(dynamicColor = value) } },
            )
            SettingsLabel(
                "Paleta de acento",
                if (settings.dynamicColor && dynamicAvailable) "Toca un color para cambiar del dinámico a una paleta fija" else "Se usa en botones, interruptores y la hoja de ajustes",
            )
            ChoiceCarousel {
                AccentPalette.entries.forEach { palette ->
                    val active = !(settings.dynamicColor && dynamicAvailable) && settings.accentPalette == palette
                    FilterChip(
                        selected = active,
                        onClick = { onUpdate { it.copy(accentPalette = palette, dynamicColor = false) } },
                        label = { Text(palette.label) },
                    )
                }
            }
            SettingsLabel(
                "Estilo de la píldora",
                "Normal: cápsula negra clásica · Liquid Glass: cristal translúcido con cáusticas, brillo y borde luminoso",
            )
            PillStylePreview(
                style = settings.pillStyle,
                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
            )
            ChoiceCarousel {
                PillStyle.entries.forEach { style ->
                    FilterChip(
                        selected = settings.pillStyle == style,
                        onClick = { onUpdate { it.copy(pillStyle = style) } },
                        label = { Text(style.label) },
                    )
                }
            }

            SettingsSection("Iconos")
            SettingsLabel(
                "Iconos por píldora y tic derecho",
                if (iconCustomCount == 0) {
                    "Toca el icono redondo de cada píldora o aviso en Inicio para cambiar su dibujo, su color y su propio tic derecho (dibujo, cuadro y color). Cada píldora tiene su tic individual."
                } else {
                    "$iconCustomCount personalizado${if (iconCustomCount == 1) "" else "s"} · toca el icono de cada fila en Inicio para cambiar su dibujo, su color o su propio tic; aquí solo quedan los iconos de Demo/Lab."
                },
            )
            OutlinedButton(
                onClick = { showOtherIcons = true },
                modifier = Modifier.fillMaxWidth().height(44.dp),
                shape = RoundedCornerShape(50),
            ) {
                Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
                Text("Otros iconos (Demo/Lab)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }

            SettingsSection("Isla")
            SettingsLabel("Widget en reposo", "Qué muestra la tarjeta en reposo")
            ChoiceCarousel {
                IdleWidgetStyle.entries.forEach { style ->
                    FilterChip(
                        selected = settings.idleWidget == style,
                        onClick = { onUpdate { it.copy(idleWidget = style) } },
                        label = { Text(style.label) },
                    )
                }
            }
            SettingsLabel("Velocidad de animación", "Escala la rigidez de los muelles de cada transición")
            ChoiceCarousel {
                IslandSettings.ANIMATION_SPEEDS.forEach { speed ->
                    FilterChip(
                        selected = kotlin.math.abs(settings.animationSpeed - speed) < 0.01f,
                        onClick = { onUpdate { it.copy(animationSpeed = speed) } },
                        label = { Text(animationSpeedLabel(speed)) },
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            SettingsSection("Comportamiento")
            SettingsSwitchRow(
                title = "Plegar tarjetas automáticamente",
                subtitle = "Las tarjetas ampliadas vuelven a la píldora tras un tiempo",
                checked = settings.autoCollapseEnabled,
                enabled = true,
                onCheckedChange = { value -> onUpdate { it.copy(autoCollapseEnabled = value) } },
            )
            SettingsSliderRow(
                title = "Tiempo para plegar",
                valueLabel = "${settings.autoCollapseSeconds} s",
                value = settings.autoCollapseSeconds.toFloat(),
                valueRange = IslandSettings.AUTO_COLLAPSE_MIN_SECONDS.toFloat()..IslandSettings.AUTO_COLLAPSE_MAX_SECONDS.toFloat(),
                steps = IslandSettings.AUTO_COLLAPSE_MAX_SECONDS - IslandSettings.AUTO_COLLAPSE_MIN_SECONDS - 1,
                enabled = settings.autoCollapseEnabled,
                onValueChange = { value -> onUpdate { it.copy(autoCollapseSeconds = value.toInt()) } },
            )
            SettingsSwitchRow(
                title = "Vibración táctil",
                subtitle = "Vibra al mantener pulsado un acceso rápido",
                checked = settings.hapticsEnabled,
                enabled = true,
                onCheckedChange = { value -> onUpdate { it.copy(hapticsEnabled = value) } },
            )
            SettingsSwitchRow(
                title = "Paneles del sistema desde Controles rápidos",
                subtitle = "Wi‑Fi/avión abren el panel de Internet; Bluetooth/No molestar abren Ajustes; la linterna usa el flash de la cámara",
                checked = settings.systemPanelsEnabled,
                enabled = true,
                onCheckedChange = { value -> onUpdate { it.copy(systemPanelsEnabled = value) } },
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            // System status alerts are configured in Home → Lock and screen (with the per-status switch
            // list); not duplicated here.
            SettingsSection("Overlay (superposición)")
            SettingsLabel(
                title = "Motor del overlay",
                subtitle = when (settings.overlayEngine) {
                    OverlayEngine.Auto -> "Accesibilidad si está activada: dibuja sobre la barra de estado y en la pantalla de bloqueo. Si está desactivada, el botón del overlay abre Accesibilidad para activarla"
                    OverlayEngine.System -> "Servicio en primer plano con «Dibujar sobre otras apps». Android dibuja este tipo de ventana por debajo de la barra de estado"
                    OverlayEngine.Accessibility -> "Overlay por AccessibilityService: dibuja sobre la barra de estado y en la pantalla de bloqueo"
                },
            )
            ChoiceCarousel {
                OverlayEngine.entries.forEach { engine ->
                    FilterChip(
                        selected = settings.overlayEngine == engine,
                        onClick = { onUpdate { it.copy(overlayEngine = engine) } },
                        label = { Text(engine.label) },
                    )
                }
            }
            when {
                settings.overlayEngine == OverlayEngine.Accessibility && !accessibilityEnabled -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "El servicio de accesibilidad aún no está activado",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(10.dp))
                        Button(
                            onClick = { OverlayState.openAccessibilitySettings(context) },
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        ) {
                            Text("Activar", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                settings.overlayEngine == OverlayEngine.Auto -> {
                    Text(
                        text = if (accessibilityEnabled) {
                            "Overlay de accesibilidad detectado · dibuja sobre la barra de estado"
                        } else {
                            "Accesibilidad desactivada · el botón del overlay abre Accesibilidad para activarla"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (accessibilityEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            // One-tap restore of every persisted setting back to IslandSettings.DEFAULTS (with confirmation).
            OutlinedButton(
                onClick = { showResetDialog = true },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(50),
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text("Restablecer valores", fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(50),
            ) {
                Text("Listo", fontWeight = FontWeight.SemiBold)
            }
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("¿Restablecer los ajustes de la isla?") },
            text = {
                Text(
                    "Se restauran los valores predeterminados de apariencia, hueco de cámara, comportamiento, " +
                        "overlay y píldoras. No se desactivan la accesibilidad ni el acceso a notificaciones.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdate { IslandSettings.DEFAULTS }
                        showResetDialog = false
                    },
                ) {
                    Text("Restablecer")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancelar")
                }
            },
        )
    }

    if (showOtherIcons) {
        OtherIconsDialog(
            settings = settings,
            onUpdate = onUpdate,
            onDismiss = { showOtherIcons = false },
        )
    }
}

/**
 * Status banner for the live camera-hole calibration. There is no picture inside the sheet: while this
 * sheet is open the running overlay pins the real compact pill at the top of the display (over the real
 * status bar and the physical camera cutout) and follows the sliders in real time. If no overlay session
 * is running, a button opens Accessibility so the user can enable it.
 */
@Composable
private fun CameraHoleLiveStatus(available: Boolean, onEnable: () -> Unit) {
    val container = if (available) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val accent = if (available) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(container)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (available) Icons.Rounded.Visibility else Icons.Rounded.Info,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = if (available) "Ajuste en directo · hueco en rojo con aro blanco" else "Vista en directo no disponible",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = if (available) {
                    "La píldora real está arriba: el hueco se resalta en rojo con un aro blanco y sigue a los sliders de ancho y alto en directo."
                } else {
                    "Activa la isla flotante (Accesibilidad) para ver la píldora real arriba, con el hueco marcado en rojo, y ajustarla en directo."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!available) {
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onEnable,
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Text("Activar", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** Physical bottom system/navigation inset in dp (0 on API < 30 or if unavailable). */
private fun windowBottomInsetDp(context: android.content.Context): Float {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return 0f
    return runCatching {
        val wm = context.getSystemService(WindowManager::class.java) ?: return 0f
        val insets = wm.currentWindowMetrics.windowInsets
            .getInsetsIgnoringVisibility(WindowInsets.Type.navigationBars() or WindowInsets.Type.systemGestures())
        insets.bottom / context.resources.displayMetrics.density
    }.getOrDefault(0f).coerceAtLeast(0f)
}

private fun snapHalfDp(value: Float): Float = (value * 2f).roundToInt() / 2f

private fun formatHoleDp(value: Float): String =
    if (abs(value - value.roundToInt()) < 0.05f) "${value.roundToInt()} dp"
    else String.format(Locale.US, "%.1f dp", value)

@Composable
private fun SettingsSection(title: String) {
    Text(
        text = title.uppercase(),
        modifier = Modifier.padding(top = 10.dp, bottom = 2.dp),
        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp, fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun SettingsLabel(title: String, subtitle: String) {
    Column(Modifier.padding(top = 2.dp)) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

/**
 * Movement arrows under the camera-hole sliders: nudges the island left/right/up/down in
 * [IslandSettings.POSITION_STEP_DP] steps from the default top-centre position, with a reset button.
 */
@Composable
private fun MoveIslandArrows(
    offsetX: Float,
    offsetY: Float,
    canReset: Boolean,
    onMove: (Float, Float) -> Unit,
    onReset: () -> Unit,
) {
    val step = IslandSettings.POSITION_STEP_DP
    val bg = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    val tint = MaterialTheme.colorScheme.primary
    @Composable
    fun Arrow(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, dx: Float, dy: Float) {
        IconButton(
            onClick = { onMove(dx, dy) },
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(bg),
        ) {
            Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(26.dp))
        }
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Arrow(Icons.Rounded.KeyboardArrowUp, "Mover arriba", 0f, -step)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Arrow(Icons.Rounded.KeyboardArrowLeft, "Mover izquierda", -step, 0f)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = String.format(Locale.US, "X %+.0f dp · Y %+.0f dp", offsetX, offsetY),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (canReset) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                TextButton(
                    onClick = onReset,
                    enabled = canReset,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.height(32.dp),
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Restablecer", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Arrow(Icons.Rounded.KeyboardArrowRight, "Mover derecha", step, 0f)
        }
        Arrow(Icons.Rounded.KeyboardArrowDown, "Mover abajo", 0f, step)
    }
}

@Composable
private fun SettingsSliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    steps: Int = 0,
    enabled: Boolean = true,
) {
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            enabled = enabled,
        )
    }
}
