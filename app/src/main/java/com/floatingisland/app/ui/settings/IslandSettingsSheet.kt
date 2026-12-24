package com.floatingisland.app.ui.settings

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.floatingisland.app.data.AccentPalette
import com.floatingisland.app.data.EntranceEffect
import com.floatingisland.app.data.IdleWidgetStyle
import com.floatingisland.app.data.IslandSettings
import com.floatingisland.app.data.OverlayEngine
import com.floatingisland.app.data.animationSpeedLabel
import com.floatingisland.app.overlay.OverlayState
import com.floatingisland.app.ui.island.IslandHolePillContent
import com.floatingisland.app.ui.theme.IslandColors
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
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun IslandSettingsSheet(
    settings: IslandSettings,
    onUpdate: ((IslandSettings) -> IslandSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dynamicAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val context = LocalContext.current
    val accessibilityConnected = OverlayState.accessibilityRunning.collectAsState().value
    val accessibilityEnabled = accessibilityConnected || OverlayState.isAccessibilityEnabled(context)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 18.dp),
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
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AccentPalette.entries.forEach { palette ->
                    val active = !(settings.dynamicColor && dynamicAvailable) && settings.accentPalette == palette
                    FilterChip(
                        selected = active,
                        onClick = { onUpdate { it.copy(accentPalette = palette, dynamicColor = false) } },
                        label = { Text(palette.label) },
                    )
                }
            }

            SettingsSection("Isla")
            SettingsLabel("Widget en reposo", "Qué muestra la tarjeta en reposo")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IdleWidgetStyle.entries.forEach { style ->
                    FilterChip(
                        selected = settings.idleWidget == style,
                        onClick = { onUpdate { it.copy(idleWidget = style) } },
                        label = { Text(style.label) },
                    )
                }
            }
            SettingsSliderRow(
                title = "Posición vertical",
                valueLabel = String.format(Locale.US, "%.0f dp", settings.islandTopOffsetDp),
                value = settings.islandTopOffsetDp,
                valueRange = IslandSettings.TOP_OFFSET_MIN_DP..IslandSettings.TOP_OFFSET_MAX_DP,
                onValueChange = { value -> onUpdate { it.copy(islandTopOffsetDp = value) } },
            )
            SettingsLabel("Velocidad de animación", "Escala la rigidez de los muelles de cada transición")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

            SettingsSection("Hueco de cámara")
            SettingsLabel(
                title = "Ajuste a la cámara frontal",
                subtitle = "Alinea el hueco con la cámara frontal de tu móvil. La cápsula lo rodea y muestra información a ambos lados, sin tapar nada detrás de la cámara.",
            )
            CameraHolePreview(
                holeWidthDp = settings.normalizedCameraHoleWidthDp,
                holeHeightDp = settings.normalizedCameraHoleHeightDp,
                enabled = settings.cameraHoleEnabled,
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (settings.cameraHoleEnabled) {
                        String.format(
                            Locale.US,
                            "Cápsula de %.0f dp de ancho · margen superior de tarjetas %.0f dp",
                            IslandDimens.compactWidthWithHole(IdleItem(), settings.normalizedCameraHoleWidthDp),
                            IslandDimens.cardHoleTopInset(settings.normalizedCameraHoleHeightDp),
                        )
                    } else {
                        "Rodear el hueco de la cámara está desactivado"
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
                        Text("Restablecer")
                    }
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

            SettingsSection("Avisos y entrada")
            SettingsSwitchRow(
                title = "Avisos de estado del sistema",
                subtitle = "Pulsos con icono + tic (sin texto) al cambiar Wi‑Fi, auriculares, Bluetooth, modo avión, No molestar, ubicación, USB, punto de acceso, NFC, ahorro de batería, timbre o datos móviles",
                checked = settings.statusPulsesEnabled,
                enabled = true,
                onCheckedChange = { value -> onUpdate { it.copy(statusPulsesEnabled = value) } },
            )
            SettingsLabel(
                "Animación de entrada",
                "Efecto alrededor de la cápsula cuando entra un aviso o una tarjeta (Ninguna = comportamiento actual)",
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EntranceEffect.entries.forEach { effect ->
                    FilterChip(
                        selected = settings.entranceEffect == effect,
                        onClick = { onUpdate { it.copy(entranceEffect = effect) } },
                        label = { Text(effect.label) },
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            SettingsSection("Overlay (superposición)")
            SettingsLabel(
                title = "Motor del overlay",
                subtitle = when (settings.overlayEngine) {
                    OverlayEngine.Auto -> "Accesibilidad si está activada: dibuja sobre la barra de estado y en la pantalla de bloqueo. Si está desactivada, el botón del overlay abre Accesibilidad para activarla"
                    OverlayEngine.System -> "Servicio en primer plano con «Dibujar sobre otras apps». Android dibuja este tipo de ventana por debajo de la barra de estado"
                    OverlayEngine.Accessibility -> "Overlay por AccessibilityService: dibuja sobre la barra de estado y en la pantalla de bloqueo"
                },
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

@Composable
private fun CameraHolePreview(holeWidthDp: Float, holeHeightDp: Float, enabled: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .height(66.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest),
        contentAlignment = Alignment.Center,
    ) {
        if (enabled) {
            val item = IdleItem(time = "9:41", batteryPercent = 76)
            val widthDp = IslandDimens.compactWidthWithHole(item, holeWidthDp)
            Box(
                modifier = Modifier
                    .requiredSize(widthDp.dp, IslandDimens.COMPACT_HEIGHT.dp)
                    .clip(RoundedCornerShape(IslandDimens.COMPACT_RADIUS.dp))
                    .background(IslandColors.Capsule),
            ) {
                IslandHolePillContent(item = item, holeWidthDp = holeWidthDp)
            }
        } else {
            Text(
                text = "El ajuste al hueco de cámara está desactivado",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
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
