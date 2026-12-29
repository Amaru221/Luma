package com.floatingisland.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import com.floatingisland.app.i18n.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.floatingisland.app.update.RemoteRelease
import com.floatingisland.app.update.UpdateManager
import com.floatingisland.app.update.UpdatePhase
import com.floatingisland.app.update.UpdateSource
import com.floatingisland.app.update.UpdateUiState
import java.util.Locale

/**
 * "Acerca de Luma" / updater dialog: shows the installed version (versionName + versionCode), checks the
 * GitHub Releases of Luma automatically when opened, renders the release notes as a readable structured
 * document (with icon chips when the notes bring emojis/icons) and offers a one-tap download + install
 * when a newer release exists. The whole update flow lives in [UpdateManager]; this is just its UI.
 */
@Composable
fun AboutVersionDialog(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val state by UpdateManager.state.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Auto-check every time the dialog opens so the user sees immediately whether a newer release exists.
    LaunchedEffect(Unit) { UpdateManager.check(context) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            // Coming back from the "install unknown apps" settings (or from the installer) retries the update.
            if (event == Lifecycle.Event.ON_RESUME) UpdateManager.onAppResumed(context)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .heightIn(min = 260.dp, max = 720.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 8.dp,
        ) {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Acerca de Luma",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                        Text(
                            text = "Versión ${state.currentVersion} · código ${state.currentVersionCode}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cerrar", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                ) {
                    Text(
                        text = "Actualizaciones conectadas a las releases de GitHub (${UpdateSource.OWNER}/${UpdateSource.REPO}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    UpdateBody(state)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp)) {
                    when (state.phase) {
                        UpdatePhase.Available -> {
                            if (state.permissionNeeded) {
                                Button(
                                    onClick = { UpdateManager.openInstallPermissionSettings(context) },
                                    modifier = Modifier.fillMaxWidth().height(46.dp),
                                    shape = RoundedCornerShape(50),
                                ) {
                                    Text("Permitir instalación", fontWeight = FontWeight.SemiBold)
                                }
                            } else {
                                Button(
                                    onClick = { UpdateManager.downloadAndInstall(context) },
                                    modifier = Modifier.fillMaxWidth().height(46.dp),
                                    shape = RoundedCornerShape(50),
                                ) {
                                    Text("Descargar e instalar", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        UpdatePhase.Checking, UpdatePhase.Downloading, UpdatePhase.Installing -> Unit
                        else -> {
                            OutlinedButton(
                                onClick = { UpdateManager.check(context) },
                                modifier = Modifier.fillMaxWidth().height(44.dp),
                                shape = RoundedCornerShape(50),
                            ) {
                                Text("Comprobar de nuevo", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (state.phase == UpdatePhase.Available) {
                            TextButton(onClick = { UpdateManager.check(context) }) {
                                Text("Comprobar de nuevo", fontSize = 12.5.sp)
                            }
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }
                        TextButton(onClick = onDismiss) { Text("Cerrar") }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateBody(state: UpdateUiState) {
    when (state.phase) {
        UpdatePhase.Idle -> StatusText("Pulsa «Comprobar de nuevo» para buscar actualizaciones en GitHub.")
        UpdatePhase.Checking -> Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(10.dp))
            StatusText("Buscando actualizaciones en GitHub…")
        }
        UpdatePhase.UpToDate -> StatusText(
            text = buildString {
                append("Tienes la última versión publicada")
                state.latestVersion?.let { append(" (v$it)") }
                append(". No hay actualizaciones disponibles.")
            },
            positive = true,
        )
        UpdatePhase.NoReleases -> StatusText(state.message ?: "Todavía no hay ninguna release publicada en GitHub.")
        UpdatePhase.Error -> StatusText(state.message ?: "No se pudo comprobar si hay actualizaciones.", error = true)
        UpdatePhase.Available -> {
            val release = state.release
            if (release != null) {
                AvailableBody(release = release, permissionNeeded = state.permissionNeeded, message = state.message)
            }
        }
        UpdatePhase.Downloading -> Column {
            StatusText("Descargando ${state.release?.versionLabel ?: "la actualización"}… ${state.progress}%")
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { state.progress.coerceIn(0, 100) / 100f },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
            StatusText("Al terminar se abrirá el instalador de Android para confirmar la actualización.")
        }
        UpdatePhase.Installing -> Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(10.dp))
            StatusText(state.message ?: "Abriendo el instalador de Android…")
        }
    }
}

@Composable
private fun AvailableBody(
    release: RemoteRelease,
    permissionNeeded: Boolean,
    message: String?,
) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(19.dp),
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (release.versionName.isNotBlank()) "Nueva versión ${release.versionLabel} disponible" else "Nueva versión disponible",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                val meta = buildString {
                    if (release.apkSize > 0L) {
                        append(String.format(Locale.US, "%.2f MB", release.apkSize / (1024.0 * 1024.0)))
                    }
                    if (release.publishedAt.length >= 10) {
                        if (isNotEmpty()) append(" · ")
                        append(release.publishedAt.take(10))
                    }
                }
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (release.notes.isNotBlank()) {
            Text(
                text = "Novedades de esta versión",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                ReleaseNotesView(notes = release.notes)
            }
        }
        if (permissionNeeded) {
            StatusText(
                message ?: "Activa «Permitir desde esta fuente» para que Luma pueda instalar la actualización y vuelve aquí.",
                error = false,
            )
        }
        TextButton(
            onClick = { UpdateManager.openReleasePage(context, release.htmlUrl) },
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 0.dp),
        ) {
            Text("Ver en GitHub", fontSize = 12.5.sp)
        }
    }
}

@Composable
private fun StatusText(
    text: String,
    positive: Boolean = false,
    error: Boolean = false,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = when {
            error -> MaterialTheme.colorScheme.error
            positive -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        fontWeight = if (positive || error) FontWeight.SemiBold else FontWeight.Normal,
    )
}
