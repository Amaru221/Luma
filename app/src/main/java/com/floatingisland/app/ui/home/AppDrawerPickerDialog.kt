package com.floatingisland.app.ui.home

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.floatingisland.app.data.AppDrawerRepository
import com.floatingisland.app.data.AppDrawerSelection
import com.floatingisland.app.data.InstalledApp
import com.floatingisland.app.data.IslandSettings
import com.floatingisland.app.i18n.Text
import com.floatingisland.app.ui.AppIconImage
import com.floatingisland.core.model.AppDrawer
import com.floatingisland.core.model.AppDrawerTool
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Material 3 picker for the long-press app drawer: built-in tools (flashlight, recorder, stopwatch)
 * plus any installed launcher app, with search, icons, checkboxes and the hard limit of 8 shortcuts.
 */
@Composable
internal fun AppDrawerPickerDialog(
    settings: IslandSettings,
    onUpdate: ((IslandSettings) -> IslandSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val selected = settings.normalizedAppDrawerEntries
    var query by remember { mutableStateOf("") }
    var installed by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        loading = true
        installed = withContext(Dispatchers.IO) { AppDrawerRepository.loadInstalledApps(context) }
        loading = false
    }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val filteredApps = remember(installed, query) {
        val needle = query.trim()
        if (needle.isEmpty()) installed
        else installed.filter {
            it.label.contains(needle, ignoreCase = true) || it.packageName.contains(needle, ignoreCase = true)
        }
    }
    val limitReached = selected.size >= AppDrawer.MAX_ENTRIES

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            // Draw edge-to-edge and pad with the real safe-drawing insets below so the footer
            // (Quitar todo / Listo) is never hidden behind the navigation bar or the keyboard.
            decorFitsSystemWindows = false,
        ),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            val maxDialogHeight = minOf(maxHeight, 640.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxDialogHeight),
                shape = RoundedCornerShape(30.dp),
                color = scheme.surfaceContainerHigh,
                tonalElevation = 8.dp,
            ) {
                Column(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 10.dp, top = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Apps y herramientas",
                            style = TextStyle(
                                color = scheme.onSurface,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.3).sp,
                            ),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Elige hasta 8 accesos para el cajón de apps",
                            style = TextStyle(
                                color = scheme.onSurfaceVariant,
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = scheme.primaryContainer,
                        contentColor = scheme.onPrimaryContainer,
                    ) {
                        Text(
                            text = "${selected.size}/${AppDrawer.MAX_ENTRIES}",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cerrar",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    placeholder = {
                        Text(
                            text = "Buscar aplicación",
                            fontSize = 13.5.sp,
                            color = scheme.onSurfaceVariant.copy(alpha = 0.75f),
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { query = "" }, modifier = Modifier.size(34.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Cerrar",
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    } else {
                        null
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    textStyle = TextStyle(fontSize = 13.5.sp),
                )
                if (limitReached) {
                    Text(
                        text = "Máximo 8 accesos. Quita uno para añadir otro.",
                        modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 6.dp),
                        style = TextStyle(
                            color = scheme.tertiary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = true),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    item(key = "header-tools") {
                        Text(
                            text = "Herramientas",
                            modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 2.dp),
                            style = TextStyle(
                                color = scheme.primary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.9.sp,
                            ),
                        )
                    }
                    items(AppDrawerTool.entries, key = { "tool:${it.id}" }) { tool ->
                        val id = AppDrawer.toolId(tool)
                        val checked = id in selected
                        val enabled = checked || AppDrawerSelection.canAdd(selected, id)
                        PickerRow(
                            label = AppDrawerRepository.toolLabel(tool),
                            subtitle = AppDrawerRepository.toolDescription(tool),
                            checked = checked,
                            enabled = enabled,
                            onClick = {
                                if (!checked && tool == AppDrawerTool.Recorder &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) !=
                                    PackageManager.PERMISSION_GRANTED
                                ) {
                                    micPermission.launch(Manifest.permission.RECORD_AUDIO)
                                }
                                onUpdate { it.copy(appDrawerEntries = AppDrawerSelection.toggle(it.appDrawerEntries, id)) }
                            },
                            leading = { ToolPickerIcon(tool) },
                        )
                    }
                    item(key = "header-apps") {
                        Text(
                            text = "Aplicaciones instaladas",
                            modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 2.dp),
                            style = TextStyle(
                                color = scheme.primary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.9.sp,
                            ),
                        )
                    }
                    if (loading) {
                        item(key = "apps-loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
                            }
                        }
                    } else if (filteredApps.isEmpty()) {
                        item(key = "apps-empty") {
                            Text(
                                text = "No hay aplicaciones disponibles",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 18.dp),
                                style = TextStyle(
                                    color = scheme.onSurfaceVariant,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                            )
                        }
                    } else {
                        items(filteredApps, key = { it.packageName }) { app ->
                            val id = AppDrawer.appId(app.packageName)
                            val checked = id in selected
                            val enabled = checked || AppDrawerSelection.canAdd(selected, id)
                            PickerRow(
                                label = app.label,
                                subtitle = null,
                                checked = checked,
                                enabled = enabled,
                                onClick = {
                                    onUpdate { it.copy(appDrawerEntries = AppDrawerSelection.toggle(it.appDrawerEntries, id)) }
                                },
                                leading = {
                                    AppIconImage(
                                        packageName = app.packageName,
                                        modifier = Modifier.size(38.dp),
                                    )
                                },
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 16.dp, top = 4.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = { onUpdate { it.copy(appDrawerEntries = emptyList()) } },
                        enabled = selected.isNotEmpty(),
                    ) {
                        Text("Quitar todo", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp),
                    ) {
                        Text("Listo", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun PickerRow(
    label: String,
    subtitle: String?,
    checked: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    leading: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val active = enabled || checked
    Surface(
        onClick = onClick,
        enabled = active,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (active) 1f else 0.5f),
        shape = RoundedCornerShape(18.dp),
        color = if (checked) scheme.secondaryContainer.copy(alpha = 0.55f) else scheme.surfaceContainerLowest.copy(alpha = 0.55f),
        contentColor = scheme.onSurface,
        border = BorderStroke(
            1.dp,
            if (checked) scheme.primary.copy(alpha = 0.45f) else scheme.outlineVariant.copy(alpha = 0.35f),
        ),
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                leading()
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = TextStyle(
                        color = scheme.onSurface,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = TextStyle(
                            color = scheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Checkbox(checked = checked, onCheckedChange = null)
        }
    }
}

@Composable
private fun ToolPickerIcon(tool: AppDrawerTool) {
    val scheme = MaterialTheme.colorScheme
    val icon: ImageVector
    val container: Color
    val content: Color
    when (tool) {
        AppDrawerTool.Flashlight -> {
            icon = Icons.Rounded.FlashlightOn
            container = scheme.tertiaryContainer
            content = scheme.onTertiaryContainer
        }
        AppDrawerTool.Recorder -> {
            icon = Icons.Rounded.Mic
            container = scheme.primaryContainer
            content = scheme.onPrimaryContainer
        }
        AppDrawerTool.Stopwatch -> {
            icon = Icons.Rounded.Timer
            container = scheme.secondaryContainer
            content = scheme.onSecondaryContainer
        }
    }
    Surface(
        modifier = Modifier.size(38.dp),
        shape = RoundedCornerShape(12.dp),
        color = container,
        contentColor = content,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}
