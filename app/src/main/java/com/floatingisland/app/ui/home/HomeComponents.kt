package com.floatingisland.app.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.floatingisland.app.i18n.Text
import com.floatingisland.app.ui.island.BrandGlyph
import com.floatingisland.app.ui.island.brandDrawable
import com.floatingisland.app.ui.island.brandTint
import com.floatingisland.core.model.ChatBrand

/**
 * New Home building blocks: editorial section headers, adaptive pill tiles with independent toggle and
 * edit buttons, compact switches, accordion groups and the shared row used by Mensajería / Sistema.
 */

/** Section header with a small tinted glyph, uppercase title and optional subtitle/action. */
@Composable
internal fun HomeSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Column(modifier = modifier.padding(top = 24.dp, bottom = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = title.uppercase(),
                modifier = Modifier.weight(1f),
                style = TextStyle(
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                ),
                maxLines = 1,
            )
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                trailing()
            }
        }
        if (subtitle != null) {
            Text(
                text = subtitle,
                modifier = Modifier.padding(
                    start = if (icon != null) 34.dp else 0.dp,
                    top = 4.dp,
                    end = 2.dp,
                ),
                style = TextStyle(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.5.sp,
                    lineHeight = 15.5.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )
        }
    }
}

/** Translucent glass card shared by Home surfaces. */
@Composable
internal fun HomeGlassCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(26.dp),
    active: Boolean = false,
    tint: Color? = null,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val accent = tint ?: scheme.primary
    val borderColor = when {
        active && tint != null -> tint.copy(alpha = 0.42f)
        active -> scheme.primary.copy(alpha = 0.40f)
        else -> Color.White.copy(alpha = 0.08f)
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        scheme.surfaceContainerHigh.copy(alpha = 0.80f),
                        scheme.surfaceContainer.copy(alpha = 0.68f),
                    )
                )
            )
            .border(BorderStroke(1.dp, borderColor), shape),
    ) {
        if (active) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(shape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.13f), Color.Transparent),
                            radius = 520f,
                        )
                    ),
            )
        }
        content()
    }
}

/** Compact Material-like switch used inside dense Home tiles and rows. */
@Composable
internal fun LumaToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val track by animateColorAsState(
        targetValue = when {
            !enabled -> Color.White.copy(alpha = 0.08f)
            checked -> scheme.primary
            else -> Color.White.copy(alpha = 0.16f)
        },
        animationSpec = tween(180),
        label = "toggleTrack",
    )
    val thumb by animateColorAsState(
        targetValue = when {
            !enabled -> Color.White.copy(alpha = 0.30f)
            checked -> scheme.onPrimary
            else -> Color.White.copy(alpha = 0.72f)
        },
        animationSpec = tween(180),
        label = "toggleThumb",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 18.dp else 0.dp,
        animationSpec = tween(180),
        label = "toggleOffset",
    )
    Box(
        modifier = modifier
            .size(width = 46.dp, height = 34.dp)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) },
            )
            .semantics { stateDescription = if (checked) "Activa" else "Desactivada" },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 40.dp, height = 23.dp)
                .clip(CircleShape)
                .background(track)
                .then(
                    if (!checked) Modifier.border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape) else Modifier
                ),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .padding(start = 2.dp)
                    .offset(x = thumbOffset)
                    .size(19.dp)
                    .clip(CircleShape)
                    .background(thumb),
            )
        }
    }
}

/** Independent pill card: tap to toggle, pencil button opens its customization panel. */
@Composable
internal fun PillTile(
    icon: ImageVector,
    tint: Color,
    container: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
    editLabel: String = "Personalizar $title",
) {
    val scheme = MaterialTheme.colorScheme
    HomeGlassCard(
        modifier = modifier.height(150.dp),
        shape = RoundedCornerShape(24.dp),
        active = checked,
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 11.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(container),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                LumaToggle(checked = checked, onCheckedChange = onCheckedChange)
            }
            Spacer(Modifier.height(4.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Switch) { onCheckedChange(!checked) },
            ) {
                Text(
                    text = title,
                    style = TextStyle(
                        color = if (checked) scheme.onSurface else scheme.onSurface.copy(alpha = 0.82f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.1).sp,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = TextStyle(
                        color = scheme.onSurfaceVariant,
                        fontSize = 10.5.sp,
                        lineHeight = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (checked) Color(0xFFA9E8C6) else Color.White.copy(alpha = 0.28f)),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (checked) "Activa" else "Desactivada",
                    style = TextStyle(
                        color = if (checked) Color(0xFFA9E8C6) else scheme.onSurfaceVariant.copy(alpha = 0.85f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    maxLines = 1,
                )
                Spacer(Modifier.weight(1f))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(scheme.primary.copy(alpha = 0.16f))
                        .clickable(role = Role.Button, onClick = onEdit)
                        .semantics { contentDescription = editLabel }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "Editar",
                        style = TextStyle(
                            color = scheme.primary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** Icon bubble of a Home feature row; optionally shows the brand glyph or a chat brand. */
@Composable
internal fun HomeIconBubble(
    icon: ImageVector,
    tint: Color,
    container: Color,
    brand: ChatBrand? = null,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    editDescription: String = "",
) {
    Box(
        modifier = modifier
            .size(36.dp)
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
        when {
            brand == ChatBrand.WhatsApp -> BrandGlyph(
                brand = brand,
                size = 24.dp,
                tint = tint,
                contentDescription = null,
            )
            brand != null -> Icon(
                painter = painterResource(brandDrawable(brand)),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(19.dp),
            )
            else -> Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

/**
 * Feature row with an independent edit button (when [onEdit] is provided) and its own switch.
 * Tapping the icon or text toggles; the pencil button opens the per-pill customization panel.
 */
@Composable
internal fun FeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    bubbleIcon: ImageVector = icon,
    tint: Color? = null,
    container: Color? = null,
    brand: ChatBrand? = null,
    onEdit: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val bubbleTint = tint ?: when {
        brand != null && checked -> brandTint(brand)
        brand != null -> brandTint(brand).copy(alpha = 0.55f)
        checked -> scheme.primary
        else -> scheme.onSurfaceVariant
    }
    val bubbleContainer = container ?: when {
        brand == ChatBrand.WhatsApp && brand != null -> Color.Transparent
        checked -> scheme.primary.copy(alpha = 0.18f)
        else -> scheme.primary.copy(alpha = 0.07f)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HomeIconBubble(
            icon = bubbleIcon,
            tint = bubbleTint,
            container = bubbleContainer,
            brand = brand,
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = TextStyle(
                    color = scheme.onSurface,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = TextStyle(
                        color = scheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        lineHeight = 14.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (onEdit != null) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onEdit)
                    .semantics { contentDescription = "Personalizar $title" },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(scheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        } else {
            Spacer(Modifier.width(4.dp))
        }
        LumaToggle(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/** Thin divider aligned with the text of a [FeatureRow]. */
@Composable
internal fun HomeRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 58.dp, end = 12.dp),
        thickness = 1.dp,
        color = Color.White.copy(alpha = 0.06f),
    )
}

/** Collapsible glass group used by Mensajería, Sistema and Isla settings. */
@Composable
internal fun HomeAccordion(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    summary: String? = null,
    iconTint: Color? = null,
    initiallyExpanded: Boolean = false,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val tint = iconTint ?: scheme.primary
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    val chevron by animateFloatAsState(if (expanded) 180f else 0f, tween(220), label = "accordionChevron")
    HomeGlassCard(modifier = modifier, shape = RoundedCornerShape(22.dp)) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { expanded = !expanded }
                    .semantics { stateDescription = if (expanded) "Expandido" else "Contraído" }
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(tint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = TextStyle(
                            color = scheme.onSurface,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val line = summary ?: subtitle
                    if (line != null) {
                        Text(
                            text = line,
                            style = TextStyle(
                                color = scheme.onSurfaceVariant,
                                fontSize = 11.sp,
                                lineHeight = 14.5.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(chevron),
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
            ) {
                Column(Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        thickness = 1.dp,
                        color = Color.White.copy(alpha = 0.07f),
                    )
                    content()
                }
            }
        }
    }
}

/** Small tonal chip used for counts/summaries next to section headers or accordions. */
@Composable
internal fun HomeCountChip(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            style = TextStyle(
                color = color,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            maxLines = 1,
        )
    }
}

/** Compact tonal action pill (e.g. "Editar orden", "Elegir apps"). */
@Composable
internal fun HomeActionPill(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    filled: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val bg = if (filled) scheme.primary else scheme.primary.copy(alpha = 0.13f)
    val fg = if (filled) scheme.onPrimary else scheme.primary
    Row(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(50))
            .background(if (enabled) bg else Color.White.copy(alpha = 0.06f))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) fg else Color.White.copy(alpha = 0.35f),
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = TextStyle(
                color = if (enabled) fg else Color.White.copy(alpha = 0.35f),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            maxLines = 1,
        )
    }
}
