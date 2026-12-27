package com.floatingisland.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.floatingisland.app.data.IconColorOption
import com.floatingisland.app.data.IconEditTarget
import com.floatingisland.app.data.IconSlot
import com.floatingisland.app.data.IslandSettings
import com.floatingisland.app.data.OTHER_ICON_SLOTS
import com.floatingisland.app.data.TickGlyph
import com.floatingisland.core.model.TickSlot
import com.floatingisland.app.data.TickStyle
import com.floatingisland.app.data.TickShape
import com.floatingisland.app.data.iconColorOption
import com.floatingisland.app.data.iconOptionId
import com.floatingisland.app.data.isSlotCustomized
import com.floatingisland.app.data.isTickCustomized
import com.floatingisland.app.data.label
import com.floatingisland.app.data.resetIconCustomization
import com.floatingisland.app.data.resetSlot
import com.floatingisland.app.data.resetTick
import com.floatingisland.app.data.tickStyleFor
import com.floatingisland.app.data.withTickStyle
import com.floatingisland.app.ui.island.IslandAlertPillContent
import com.floatingisland.app.ui.island.slotVectorFor
import com.floatingisland.app.ui.island.tickGlyphVector
import com.floatingisland.app.ui.theme.IslandColors
import com.floatingisland.app.ui.theme.LocalIslandPalette
import com.floatingisland.core.model.AlertIcon
import com.floatingisland.core.model.IslandAlert

/**
 * Per-pill icon editor opened from a Home switch row: shows only that row's [IconEditTarget.slot]
 * (glyph options + colour swatches) and, when the row fires alert pulses, the shared right-hand tick
 * section (glyph, chip shape, colour). Every tap calls [onUpdate] immediately, so the real pill and
 * the Home row change live. The Home row itself shows the chosen glyph and colour.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IconSlotEditorDialog(
    target: IconEditTarget,
    settings: IslandSettings,
    onUpdate: ((IslandSettings) -> IslandSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    if (!target.isValid) return
    val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.88f).dp
    val slot = target.slot
    val tickSlot = target.tickSlot
    val title = slot?.label ?: "Tic derecho"
    val subtitle = when {
        slot != null && tickSlot != null -> "${slot.hint} · y el tic derecho de ${tickSlot.label}"
        slot != null -> slot.hint
        tickSlot != null -> "Tic derecho solo para ${tickSlot.label}."
        else -> "El tic que aparece a la derecha de los avisos."
    }
    val canReset = (slot != null && settings.isSlotCustomized(slot)) ||
        (tickSlot != null && settings.isTickCustomized(tickSlot))

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 16.dp)
                .height(maxHeight),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 2.dp,
        ) {
            Column(Modifier.padding(top = 14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 21.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cerrar editor de icono", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp)
                        .padding(top = 8.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (slot != null) {
                        SlotEditorSection(slot = slot, settings = settings, onUpdate = onUpdate)
                    }
                    if (slot != null && tickSlot != null) {
                        Spacer(Modifier.height(4.dp))
                    }
                    if (tickSlot != null) {
                        TickEditorSection(tickSlot = tickSlot, settings = settings, onUpdate = onUpdate)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            onUpdate {
                                var next = it
                                if (slot != null) next = next.resetSlot(slot)
                                if (tickSlot != null) next = next.resetTick(tickSlot)
                                next
                            }
                        },
                        enabled = canReset,
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(50),
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restablecer", fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, maxLines = 1)
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.weight(0.7f).height(46.dp),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text("Listo", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/** Glyph options and colour swatches for one [slot], with a live preview chip of the resolved look. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SlotEditorSection(
    slot: IconSlot,
    settings: IslandSettings,
    onUpdate: ((IslandSettings) -> IslandSettings) -> Unit,
) {
    val optionId = settings.iconOptionId(slot)
    val option = slot.option(optionId)
    val colorOption = settings.iconColorOption(slot)
    val color = previewColor(slot, colorOption)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.20f))
                .border(1.dp, color.copy(alpha = 0.35f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = slotVectorFor(slot, optionId),
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = slot.label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "${option.label} · ${colorOption.label}" +
                    if (settings.isSlotCustomized(slot)) " · personalizado" else "",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = if (settings.isSlotCustomized(slot)) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    PickerLabel("Icono")
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        slot.options.forEach { opt ->
            FilterChip(
                selected = optionId == opt.id,
                onClick = { onUpdate { it.copy(iconChoices = it.iconChoices + (slot to opt.id)) } },
                label = { Text(opt.label, fontSize = 12.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = slotVectorFor(slot, opt.id),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
            )
        }
    }
    PickerLabel("Color")
    ColorSwatches(
        selected = colorOption,
        autoDescription = "Automático (color de diseño de ${slot.label})",
        onSelect = { picked ->
            onUpdate {
                it.copy(
                    iconColors = if (picked == IconColorOption.Auto) it.iconColors - slot
                    else it.iconColors + (slot to picked)
                )
            }
        },
    )
    if (settings.isSlotCustomized(slot)) {
        TextButton(onClick = { onUpdate { it.resetSlot(slot) } }) {
            Text("Restablecer solo ${slot.label}", fontSize = 12.5.sp)
        }
    }
}

/** Per-pill right-hand tick editor: glyph, chip shape and colour stored only for [tickSlot]. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TickEditorSection(
    tickSlot: TickSlot,
    settings: IslandSettings,
    onUpdate: ((IslandSettings) -> IslandSettings) -> Unit,
) {
    val style = settings.tickStyleFor(tickSlot)
    SectionHeader("Tic derecho de ${tickSlot.label}", "Solo cambia el tic de esta píldora o aviso; el resto conserva el suyo.")
    IconTickPreview(settings, tickSlot = tickSlot)
    PickerLabel("Icono")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TickGlyph.entries.forEach { glyph ->
            FilterChip(
                selected = style.glyph == glyph,
                onClick = { onUpdate { it.withTickStyle(tickSlot, it.tickStyleFor(tickSlot).copy(glyph = glyph)) } },
                label = { Text(glyph.label, fontSize = 12.sp) },
                leadingIcon = {
                    Icon(tickGlyphVector(glyph), contentDescription = null, modifier = Modifier.size(16.dp))
                },
            )
        }
    }
    PickerLabel("Cuadro")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TickShape.entries.forEach { shape ->
            FilterChip(
                selected = style.shape == shape,
                onClick = { onUpdate { it.withTickStyle(tickSlot, it.tickStyleFor(tickSlot).copy(shape = shape)) } },
                label = { Text(shape.label, fontSize = 12.sp) },
            )
        }
    }
    PickerLabel("Color del tic")
    ColorSwatches(
        selected = style.color,
        autoDescription = "Automático (color del tema)",
        onSelect = { color -> onUpdate { it.withTickStyle(tickSlot, it.tickStyleFor(tickSlot).copy(color = color)) } },
    )
    if (style != TickStyle()) {
        TextButton(onClick = { onUpdate { it.resetTick(tickSlot) } }) {
            Text("Restablecer solo el tic de ${tickSlot.label}", fontSize = 12.5.sp)
        }
    }
}

/**
 * Slots without a Home switch (Timer, Recording, Transfer, Barcode, Notes, App search): still editable
 * in one place from Settings → Iconos → «Otros iconos», with the same option + colour editor per row.
 */
@Composable
fun OtherIconsDialog(
    settings: IslandSettings,
    onUpdate: ((IslandSettings) -> IslandSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.88f).dp
    var expandedSlot by remember { mutableStateOf<IconSlot?>(null) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 16.dp)
                .height(maxHeight),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 2.dp,
        ) {
            Column(Modifier.padding(top = 14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Otros iconos",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 21.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Píldoras de Demo/Lab sin interruptor en Inicio · se aplica al instante",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cerrar otros iconos", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp)
                        .padding(top = 8.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OTHER_ICON_SLOTS.forEach { slot ->
                        SlotCustomizationRow(
                            slot = slot,
                            settings = settings,
                            expanded = expandedSlot == slot,
                            onToggle = { expandedSlot = if (expandedSlot == slot) null else slot },
                            onUpdate = onUpdate,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { onUpdate { it.resetIconCustomization() } },
                        enabled = settings.isTickCustomized() || IconSlot.entries.any { settings.isSlotCustomized(it) },
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(50),
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restablecer todo", fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, maxLines = 1)
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.weight(0.7f).height(46.dp),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text("Listo", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------ preview

/** Shared tick preview (Home, settings sheet and the icon editor): real alert pill in a black capsule. */
@Composable
internal fun IconTickPreview(settings: IslandSettings, tickSlot: TickSlot? = null, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Vista previa",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // Real alert pill content (same composable used by the overlay) inside a pure-black capsule, keyed
        // on the tick configuration so the pop/halo animation replays after every change.
        val previewSlot = tickSlot ?: TickSlot.FullCharge
        val previewStyle = settings.tickStyleFor(previewSlot)
        key(previewSlot, previewStyle) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(50))
                    .background(IslandColors.CapsulePill)
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                IslandAlertPillContent(
                    alert = IslandAlert(
                        title = "Carga completa",
                        icon = AlertIcon.Check,
                        accent = 0xFFA9E8C6,
                        holdMs = 1_500L,
                        serial = 1L,
                        tickSlot = previewSlot,
                    ),
                )
            }
        }
        Text(
            text = tickSummary(settings, previewSlot),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

internal fun tickSummary(settings: IslandSettings, tickSlot: TickSlot = TickSlot.FullCharge): String {
    val style = settings.tickStyleFor(tickSlot)
    val glyph = style.glyph.label
    val shape = when (style.shape) {
        TickShape.Circle -> "cuadro redondo"
        TickShape.RoundedSquare -> "cuadro cuadrado redondeado"
        TickShape.Square -> "cuadro cuadrado"
        TickShape.Diamond -> "cuadro en rombo"
        TickShape.None -> "sin cuadro"
    }
    val color = style.color.label.lowercase()
    return "$glyph · $shape · color $color"
}

// ------------------------------------------------------------------------------------------------ slot row

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SlotCustomizationRow(
    slot: IconSlot,
    settings: IslandSettings,
    expanded: Boolean,
    onToggle: () -> Unit,
    onUpdate: ((IslandSettings) -> IslandSettings) -> Unit,
) {
    val optionId = settings.iconOptionId(slot)
    val option = slot.option(optionId)
    val colorOption = settings.iconColorOption(slot)
    val color = previewColor(slot, colorOption)
    val customized = settings.isSlotCustomized(slot)
    val shape = RoundedCornerShape(16.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (expanded) MaterialTheme.colorScheme.surfaceContainerHighest
                else MaterialTheme.colorScheme.surfaceContainerLow
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Button, onClick = onToggle)
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = slotVectorFor(slot, optionId),
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = slot.label,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = "${option.label} · ${colorOption.label}" + if (customized) " · personalizado" else "",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = if (customized) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Cerrar ${slot.label}" else "Personalizar ${slot.label}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (expanded) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = slot.hint,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SlotEditorSection(slot = slot, settings = settings, onUpdate = onUpdate)
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------ pieces

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PickerLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 2.dp),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorSwatches(
    selected: IconColorOption,
    autoDescription: String,
    onSelect: (IconColorOption) -> Unit,
) {
    val palette = LocalIslandPalette.current
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        IconColorOption.entries.forEach { option ->
            val active = option == selected
            val label = if (option == IconColorOption.Auto) autoDescription else "Color ${option.label}"
            val fill: Brush = if (option == IconColorOption.Auto) {
                Brush.sweepGradient(listOf(palette.primary, IslandColors.Sky, IslandColors.Violet, palette.primary))
            } else {
                SolidColor(Color(option.argb ?: 0xFFFFFFFF))
            }
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(fill)
                    .border(
                        width = if (active) 2.5.dp else 1.dp,
                        color = if (active) Color.White else Color.White.copy(alpha = 0.22f),
                        shape = CircleShape,
                    )
                    .semantics {
                        contentDescription = label
                        this.selected = active
                    }
                    .clickable(role = Role.RadioButton) { onSelect(option) },
                contentAlignment = Alignment.Center,
            ) {
                when {
                    option == IconColorOption.Auto -> Text(
                        text = "A",
                        color = Color(0xFF0B0D12),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                    )
                    active -> Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color(0xFF0B0D12),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

/** Colour used by the compact preview chip of a slot: the override or a close approximation of its designed colour. */
@Composable
internal fun previewColor(slot: IconSlot, colorOption: IconColorOption): Color {
    colorOption.argb?.let { return Color(it) }
    val palette = LocalIslandPalette.current
    return when (slot) {
        IconSlot.Charging -> Color(0xFF5BE38F)
        IconSlot.LowBattery -> Color(0xFFFF8E86)
        IconSlot.Flashlight -> IslandColors.Amber
        IconSlot.Volume -> IslandColors.Sky
        IconSlot.Timer -> IslandColors.Blue
        IconSlot.Recording -> IslandColors.Red
        IconSlot.Transfer -> IslandColors.Mint
        IconSlot.Navigation -> IslandColors.Sky
        IconSlot.Barcode -> IslandColors.MintBright
        IconSlot.Notes -> IslandColors.Mint
        IconSlot.Search -> IslandColors.Violet
        IconSlot.IdleWeather -> IslandColors.Amber
        IconSlot.Message -> IslandColors.Mint
        IconSlot.Call -> Color(0xFF66E09A)
        IconSlot.Tailscale -> Color(0xFF5BE38F)
        IconSlot.LockPulse -> palette.primary
        IconSlot.Wifi -> IslandColors.Mint
        IconSlot.Bluetooth -> IslandColors.Blue
        IconSlot.Headphones -> IslandColors.Mint
        IconSlot.Airplane -> IslandColors.Violet
        IconSlot.Dnd -> IslandColors.Coral
        IconSlot.Location -> IslandColors.Mint
        IconSlot.Usb -> IslandColors.Mint
        IconSlot.Hotspot -> IslandColors.Mint
        IconSlot.Nfc -> IslandColors.Mint
        IconSlot.PowerSave -> IslandColors.Mint
        IconSlot.Silent -> IslandColors.Mint
        IconSlot.Vibrate -> IslandColors.Mint
        IconSlot.MobileData -> IslandColors.Mint
    }
}
