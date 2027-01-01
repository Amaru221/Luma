package com.floatingisland.app.ui.home

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.floatingisland.app.data.IslandSettings
import com.floatingisland.app.i18n.Text
import com.floatingisland.core.machine.PillOrder
import com.floatingisland.core.model.IslandKind

/**
 * N16: editor for the free order of pills/widgets. The top of the list has the highest priority; moving
 * an entry persists the order and the overlay re-sorts its current stage/queue immediately. Defaults to
 * the recommended order, so untouched installs keep the original priority behaviour.
 */
@Composable
internal fun PillOrderDialog(
    settings: IslandSettings,
    onUpdate: ((IslandSettings) -> IslandSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    val order = settings.normalizedPillOrder
    val scheme = MaterialTheme.colorScheme
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .heightIn(max = 640.dp),
            shape = RoundedCornerShape(30.dp),
            color = scheme.surfaceContainerHigh,
            tonalElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 12.dp, top = 20.dp, bottom = 12.dp),
            ) {
                Text(
                    text = "Orden libre de píldoras",
                    style = TextStyle(
                        color = scheme.onSurface,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                    ),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Arriba = más prioridad. Las píldoras activas se ordenan y desempatan según esta lista.",
                    style = TextStyle(
                        color = scheme.onSurfaceVariant,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    modifier = Modifier.padding(end = 8.dp),
                )
                Spacer(Modifier.height(12.dp))
                order.kinds.forEachIndexed { index, kind ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(scheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = TextStyle(
                                    color = scheme.primary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = islandKindLabel(kind),
                            style = TextStyle(
                                color = scheme.onSurface,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        val canUp = index > 0
                        val canDown = index < order.kinds.lastIndex
                        IconButton(
                            onClick = {
                                val moved = PillOrder.moved(order, kind, -1)
                                onUpdate { it.copy(pillOrder = moved.kinds.map { k -> k.name }) }
                            },
                            enabled = canUp,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowUp,
                                contentDescription = "Mover arriba",
                                tint = if (canUp) scheme.onSurface else scheme.onSurface.copy(alpha = 0.22f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(
                            onClick = {
                                val moved = PillOrder.moved(order, kind, 1)
                                onUpdate { it.copy(pillOrder = moved.kinds.map { k -> k.name }) }
                            },
                            enabled = canDown,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Mover abajo",
                                tint = if (canDown) scheme.onSurface else scheme.onSurface.copy(alpha = 0.22f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = { onUpdate { it.copy(pillOrder = emptyList()) } },
                        enabled = !order.isDefault,
                    ) {
                        Text("Restablecer orden", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    ) {
                        Text("Listo", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

internal fun islandKindLabel(kind: IslandKind): String = when (kind) {
    IslandKind.Call -> "Llamada"
    IslandKind.Navigation -> "Navegación"
    IslandKind.Notice -> "Aviso"
    IslandKind.Tailscale -> "Tailscale"
    IslandKind.Charging -> "Carga (batería)"
    IslandKind.Flashlight -> "Linterna"
    IslandKind.Recording -> "Grabación"
    IslandKind.Timer -> "Temporizador"
    IslandKind.Volume -> "Volumen"
    IslandKind.Controls -> "Controles"
    IslandKind.Barcode -> "Código QR"
    IslandKind.Music -> "Música"
    IslandKind.Transfer -> "Transferencia"
    IslandKind.Notification -> "Notificaciones"
    IslandKind.Notes -> "Notas"
    IslandKind.AppSearch -> "Búsqueda"
    IslandKind.AppDrawer -> "Cajón de apps"
    IslandKind.Idle -> "Idle"
}
