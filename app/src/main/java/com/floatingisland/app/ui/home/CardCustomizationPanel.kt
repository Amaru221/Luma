package com.floatingisland.app.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.floatingisland.app.data.CardCustomization
import com.floatingisland.app.data.CardFinish
import com.floatingisland.app.data.CardKind
import com.floatingisland.app.data.IconColorOption
import com.floatingisland.app.data.IdleWidgetStyle
import com.floatingisland.app.data.IslandSettings
import com.floatingisland.app.data.PillStyle
import com.floatingisland.app.data.cardCustomization
import com.floatingisland.app.data.iconColorOption
import com.floatingisland.app.data.iconOptionId
import com.floatingisland.app.data.resetCardCustomization
import com.floatingisland.app.data.withCardCustomization
import com.floatingisland.app.i18n.Text
import com.floatingisland.app.ui.island.slotVectorFor

private data class CardLook(
    val icon: ImageVector,
    val heading: String,
    val sample: String,
    val accent: Color,
    val top: Color,
    val bottom: Color,
)

private fun lookFor(kind: CardKind): CardLook = when (kind) {
    CardKind.Idle -> CardLook(
        icon = Icons.Rounded.AutoAwesome,
        heading = "Widget en reposo",
        sample = "10:05 · 22° · Batería 82 %",
        accent = Color(0xFF7FE3F0),
        top = Color(0xFF12223A),
        bottom = Color(0xFF070B16),
    )
    CardKind.Charging -> CardLook(
        icon = Icons.Rounded.AutoAwesome,
        heading = "Carga",
        sample = "82 % · 24,0 W · 45 min",
        accent = Color(0xFF8CE07F),
        top = Color(0xFF0C1B13),
        bottom = Color(0xFF07120C),
    )
    CardKind.Call -> CardLook(
        icon = Icons.Rounded.AutoAwesome,
        heading = "Llamada",
        sample = "Mamá · En llamada",
        accent = Color(0xFF8BE9A8),
        top = Color(0xFF0D1A14),
        bottom = Color(0xFF070A09),
    )
    CardKind.Music -> CardLook(
        icon = Icons.Rounded.MusicNote,
        heading = "Música",
        sample = "Artista · Canción",
        accent = Color(0xFFFF8FB3),
        top = Color(0xFF21141A),
        bottom = Color(0xFF0A090C),
    )
    CardKind.Flashlight -> CardLook(
        icon = Icons.Rounded.FlashlightOn,
        heading = "Linterna",
        sample = "Brillo 80 %",
        accent = Color(0xFFFFB74D),
        top = Color(0xFF16120C),
        bottom = Color(0xFF070605),
    )
    CardKind.Volume -> CardLook(
        icon = Icons.Rounded.AutoAwesome,
        heading = "Volumen",
        sample = "Volumen 70 %",
        accent = Color(0xFF7FE3F0),
        top = Color(0xFF111324),
        bottom = Color(0xFF07070F),
    )
    CardKind.Notification -> CardLook(
        icon = Icons.Rounded.AutoAwesome,
        heading = "Notificación",
        sample = "Lucía · ¿Vienes a cenar?",
        accent = Color(0xFFA9E8C6),
        top = Color(0xFF101512),
        bottom = Color(0xFF070908),
    )
    CardKind.Navigation -> CardLook(
        icon = Icons.Rounded.AutoAwesome,
        heading = "Navegación",
        sample = "Gira a la derecha · 300 m",
        accent = Color(0xFF8FC7FF),
        top = Color(0xFF0B1626),
        bottom = Color(0xFF060A12),
    )
    CardKind.Tailscale -> CardLook(
        icon = Icons.Rounded.AutoAwesome,
        heading = "Tailscale",
        sample = "Conectado",
        accent = Color(0xFF5BE38F),
        top = Color(0xFF0C1A14),
        bottom = Color(0xFF070B09),
    )
    CardKind.Timer -> CardLook(
        icon = Icons.Rounded.Timer,
        heading = "Temporizador",
        sample = "05:00 · En marcha",
        accent = Color(0xFF8FC7FF),
        top = Color(0xFF0E1426),
        bottom = Color(0xFF070A14),
    )
    CardKind.Recording -> CardLook(
        icon = Icons.Rounded.Mic,
        heading = "Grabación",
        sample = "01:15 · Grabando",
        accent = Color(0xFFFF5A66),
        top = Color(0xFF1B0E11),
        bottom = Color(0xFF090607),
    )
    CardKind.Transfer -> CardLook(
        icon = Icons.Rounded.Download,
        heading = "Transferencia",
        sample = "Descargando · 64 %",
        accent = Color(0xFFA9E8C6),
        top = Color(0xFF0C1714),
        bottom = Color(0xFF060B09),
    )
}

private fun cardIcon(kind: CardKind, settings: IslandSettings): ImageVector = when (kind) {
    CardKind.Idle -> slotVectorFor(
        com.floatingisland.app.data.IconSlot.IdleWeather,
        settings.iconOptionId(com.floatingisland.app.data.IconSlot.IdleWeather),
    )
    CardKind.Charging -> slotVectorFor(
        com.floatingisland.app.data.IconSlot.Charging,
        settings.iconOptionId(com.floatingisland.app.data.IconSlot.Charging),
    )
    CardKind.Call -> slotVectorFor(
        com.floatingisland.app.data.IconSlot.Call,
        settings.iconOptionId(com.floatingisland.app.data.IconSlot.Call),
    )
    CardKind.Flashlight -> slotVectorFor(
        com.floatingisland.app.data.IconSlot.Flashlight,
        settings.iconOptionId(com.floatingisland.app.data.IconSlot.Flashlight),
    )
    CardKind.Volume -> slotVectorFor(
        com.floatingisland.app.data.IconSlot.Volume,
        settings.iconOptionId(com.floatingisland.app.data.IconSlot.Volume),
    )
    CardKind.Notification -> slotVectorFor(
        com.floatingisland.app.data.IconSlot.Message,
        settings.iconOptionId(com.floatingisland.app.data.IconSlot.Message),
    )
    CardKind.Navigation -> slotVectorFor(
        com.floatingisland.app.data.IconSlot.Navigation,
        settings.iconOptionId(com.floatingisland.app.data.IconSlot.Navigation),
    )
    CardKind.Tailscale -> slotVectorFor(
        com.floatingisland.app.data.IconSlot.Tailscale,
        settings.iconOptionId(com.floatingisland.app.data.IconSlot.Tailscale),
    )
    CardKind.Music, CardKind.Timer, CardKind.Recording, CardKind.Transfer -> lookFor(kind).icon
}

/** Accent resolved for a card: explicit override, slot icon colour, or its designed accent. */
internal fun CardKind.resolvedAccent(settings: IslandSettings, custom: CardCustomization): Color {
    val override = custom.accent.argb?.let { Color(it) }
    if (override != null) return override
    val slot = when (this) {
        CardKind.Idle -> com.floatingisland.app.data.IconSlot.IdleWeather
        CardKind.Charging -> com.floatingisland.app.data.IconSlot.Charging
        CardKind.Call -> com.floatingisland.app.data.IconSlot.Call
        CardKind.Flashlight -> com.floatingisland.app.data.IconSlot.Flashlight
        CardKind.Volume -> com.floatingisland.app.data.IconSlot.Volume
        CardKind.Notification -> com.floatingisland.app.data.IconSlot.Message
        CardKind.Navigation -> com.floatingisland.app.data.IconSlot.Navigation
        CardKind.Tailscale -> com.floatingisland.app.data.IconSlot.Tailscale
        else -> null
    }
    val slotColor = slot?.let { settings.iconColorOption(it).argb?.let { argb -> Color(argb) } }
    return slotColor ?: lookFor(this).accent
}

private fun effectiveGlass(kind: CardKind, settings: IslandSettings, custom: CardCustomization, preview: Boolean = false): Boolean =
    when (custom.finish) {
        CardFinish.Glass -> true
        CardFinish.Solid -> false
        CardFinish.Auto -> settings.pillStyle == PillStyle.LiquidGlass
    }

/**
 * Per-card / per-widget customization dialog opened from Home → Tarjetas y widgets. It edits only
 * [kind]'s finish and accent, plus the Idle widget style/extras when the card is the rest widget.
 */
@Composable
fun CardCustomizationPanel(
    kind: CardKind,
    settings: IslandSettings,
    onUpdate: ((IslandSettings) -> IslandSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val custom = settings.cardCustomization(kind)
    val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.92f).dp
    val accent = kind.resolvedAccent(settings, custom)
    val look = lookFor(kind)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp)
                .heightIn(max = maxHeight),
            shape = RoundedCornerShape(30.dp),
            color = scheme.surfaceContainerHigh,
            tonalElevation = 3.dp,
        ) {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cerrar personalización de tarjeta",
                            tint = scheme.onSurfaceVariant,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = cardIcon(kind, settings),
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = kind.label,
                            style = TextStyle(
                                color = scheme.onSurface,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.2).sp,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Personaliza solo esta tarjeta.",
                            style = TextStyle(
                                color = scheme.onSurfaceVariant,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            maxLines = 1,
                        )
                    }
                    IconButton(
                        onClick = {
                            onUpdate { current -> current.resetCardCustomization(kind) }
                        },
                        enabled = !custom.isDefault,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = "Restablecer tarjeta",
                            tint = if (!custom.isDefault) scheme.onSurfaceVariant else scheme.onSurfaceVariant.copy(alpha = 0.35f),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(top = 6.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    CardLookPreview(
                        kind = kind,
                        settings = settings,
                        custom = custom,
                        icon = cardIcon(kind, settings),
                        look = look,
                        accent = accent,
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CardPanelLabel("Acabado")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CardFinish.entries.forEach { finish ->
                                FinishTile(
                                    finish = finish,
                                    selected = custom.finish == finish,
                                    onClick = {
                                        onUpdate { current ->
                                            current.withCardCustomization(kind) { it.copy(finish = finish) }
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        Text(
                            text = when (custom.finish) {
                                CardFinish.Auto -> "Automático sigue el estilo global de la píldora."
                                CardFinish.Solid -> "Sólida: fondo opaco, sin transparencia."
                                CardFinish.Glass -> "Cristal: fondo translúcido que deja ver lo que hay detrás."
                            },
                            style = TextStyle(
                                color = scheme.onSurfaceVariant,
                                fontSize = 11.5.sp,
                                lineHeight = 15.5.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CardPanelLabel("Color de acento")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CardColorSwatch(
                                option = IconColorOption.Auto,
                                selected = custom.accent == IconColorOption.Auto,
                                onClick = {
                                    onUpdate { current ->
                                        current.withCardCustomization(kind) { it.copy(accent = IconColorOption.Auto) }
                                    }
                                },
                            )
                            IconColorOption.entries.filter { it.argb != null }.forEach { option ->
                                CardColorSwatch(
                                    option = option,
                                    selected = custom.accent == option,
                                    onClick = {
                                        onUpdate { current ->
                                            current.withCardCustomization(kind) { it.copy(accent = option) }
                                        }
                                    },
                                )
                            }
                        }
                        if (custom.accent == IconColorOption.Auto) {
                            Text(
                                text = "Automático usa el color propio de la tarjeta.",
                                style = TextStyle(
                                    color = scheme.onSurfaceVariant,
                                    fontSize = 11.5.sp,
                                    lineHeight = 15.5.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                            )
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(accent),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = custom.accent.label,
                                    style = TextStyle(
                                        color = scheme.onSurface,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                )
                            }
                        }
                    }

                    if (kind == CardKind.Idle) {
                        CardPanelLabel("Estilo del widget")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            IdleWidgetStyle.entries.forEach { style ->
                                IdleStyleTile(
                                    label = style.label,
                                    selected = settings.idleWidget == style,
                                    onClick = {
                                        onUpdate { current -> current.copy(idleWidget = style) }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        Text(
                            text = "Elige qué muestra la tarjeta principal en reposo.",
                            style = TextStyle(
                                color = scheme.onSurfaceVariant,
                                fontSize = 11.5.sp,
                                lineHeight = 15.5.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                        CardPanelLabel("Widgets adicionales")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                IdleWidgetStyle.Clock to "Reloj",
                                IdleWidgetStyle.Weather to "Tiempo",
                            ).forEach { (style, label) ->
                                val selected = style in settings.extraIdleStyles
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onUpdate { current ->
                                            val next = current.extraIdleStyles.toMutableSet()
                                            if (selected) next.remove(style) else next.add(style)
                                            current.copy(idleExtraWidgets = next.map { it.name }.toSet())
                                        }
                                    },
                                    label = { Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Medium) },
                                )
                            }
                        }
                        Text(
                            text = "Añade widgets de reloj y tiempo además del principal; se recorren deslizando o desde la pila",
                            style = TextStyle(
                                color = scheme.onSurfaceVariant,
                                fontSize = 11.5.sp,
                                lineHeight = 15.5.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                        if (!settings.idlePillEnabled) {
                            Text(
                                text = "Activa la píldora en reposo en Píldoras para ver este widget.",
                                style = TextStyle(
                                    color = scheme.tertiary,
                                    fontSize = 11.5.sp,
                                    lineHeight = 15.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(top = 4.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            onUpdate { current -> current.resetCardCustomization(kind) }
                        },
                        enabled = !custom.isDefault,
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text("Restablecer tarjeta", fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, maxLines = 1)
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.weight(0.62f).height(46.dp),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text("Listo", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CardPanelLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = TextStyle(
            color = MaterialTheme.colorScheme.primary,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.9.sp,
        ),
    )
}

@Composable
private fun CardLookPreview(
    kind: CardKind,
    settings: IslandSettings,
    custom: CardCustomization,
    icon: ImageVector,
    look: CardLook,
    accent: Color,
) {
    val glass = effectiveGlass(kind, settings, custom, preview = true)
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF6D60E8), Color(0xFF2FB7C4), Color(0xFFFFB35C))
                )
            ),
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            look.top.copy(alpha = if (glass) 0.58f else 1f),
                            look.bottom.copy(alpha = if (glass) 0.62f else 1f),
                        )
                    )
                ),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = if (glass) 0.34f else 0.26f), Color.Transparent),
                        center = androidx.compose.ui.geometry.Offset(120f, 0f),
                        radius = 420f,
                    )
                ),
        )
        if (custom.accent != IconColorOption.Auto) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(1.2.dp, accent.copy(alpha = 0.60f), shape),
            )
        }
        Column(
            modifier = Modifier.align(Alignment.CenterStart).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = look.heading,
                        style = TextStyle(
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = look.sample,
                        style = TextStyle(
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .width(118.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.14f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.64f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(accent),
                )
            }
        }
        Text(
            text = if (glass) "Cristal" else "Sólida",
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.35f))
                .padding(horizontal = 8.dp, vertical = 3.dp),
            style = TextStyle(
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
            ),
        )
    }
}

@Composable
private fun FinishTile(
    finish: CardFinish,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (selected) scheme.primary.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.04f))
            .border(
                BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) scheme.primary else Color.White.copy(alpha = 0.10f),
                ),
                shape,
            )
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val previewShape = RoundedCornerShape(7.dp)
        Box(
            modifier = Modifier
                .size(width = 40.dp, height = 24.dp)
                .clip(previewShape)
                .background(
                    when (finish) {
                        CardFinish.Auto -> Brush.linearGradient(
                            listOf(Color(0xFF141726), Color(0xFF6F7BF7))
                        )
                        CardFinish.Solid -> Brush.linearGradient(
                            listOf(Color(0xFF15161F), Color(0xFF06070B))
                        )
                        CardFinish.Glass -> Brush.linearGradient(
                            listOf(
                                Color(0xFF7C6BFF).copy(alpha = 0.72f),
                                Color(0xFF31C8C8).copy(alpha = 0.55f),
                                Color(0xFFFFB347).copy(alpha = 0.60f),
                            )
                        )
                    }
                )
                .border(1.dp, Color.White.copy(alpha = 0.22f), previewShape),
        )
        Text(
            text = finish.label,
            style = TextStyle(
                color = if (selected) scheme.primary else scheme.onSurface,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

@Composable
private fun IdleStyleTile(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) scheme.primary.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.04f))
            .border(
                BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) scheme.primary else Color.White.copy(alpha = 0.10f),
                ),
                shape,
            )
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = TextStyle(
                color = if (selected) scheme.primary else scheme.onSurface,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

@Composable
private fun CardColorSwatch(
    option: IconColorOption,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = CircleShape
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(shape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = option.label }
            .then(
                if (selected) Modifier.border(2.dp, scheme.onSurface, shape).padding(3.dp)
                else Modifier.border(1.dp, Color.White.copy(alpha = 0.14f), shape).padding(3.dp)
            ),
        contentAlignment = Alignment.Center,
    ) {
        val argb = option.argb
        if (argb == null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(shape)
                    .background(
                        Brush.sweepGradient(
                            listOf(
                                Color(0xFFA9E8C6), Color(0xFF8FC7FF), Color(0xFFC7B8FF),
                                Color(0xFFFFB3D1), Color(0xFFFFC26B), Color(0xFFA9E8C6),
                            )
                        )
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = Color(0xFF0B0C14),
                    modifier = Modifier.size(15.dp),
                )
            }
        } else {
            val color = Color(argb)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(shape)
                    .background(color),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = if (color.luminance() > 0.55f) Color(0xFF0B0C14) else Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}
