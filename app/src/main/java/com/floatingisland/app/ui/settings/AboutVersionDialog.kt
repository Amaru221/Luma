package com.floatingisland.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.floatingisland.app.update.RemoteRelease
import com.floatingisland.app.update.UpdateCheck
import com.floatingisland.app.update.UpdateManager
import com.floatingisland.app.update.UpdatePhase
import com.floatingisland.app.update.UpdateSource
import com.floatingisland.app.update.UpdateUiState
import java.util.Locale
import kotlin.math.roundToInt

/**
 * "Acerca de la versión" dialog: shows the installed version (versionName + versionCode), checks the
 * GitHub Releases of Luma automatically when opened, and offers a one-tap download + install when a
 * newer release exists. The whole update flow lives in [UpdateManager]; this is just its UI.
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

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "Acerca de la versión",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = "Luma",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Versión ${state.currentVersion} · código ${state.currentVersionCode}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Actualizaciones conectadas a las releases de GitHub (${UpdateSource.OWNER}/${UpdateSource.REPO}).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                UpdateBody(state)
            }
        },
        confirmButton = {
            when (state.phase) {
                UpdatePhase.Available -> {
                    if (state.permissionNeeded) {
                        Button(onClick = { UpdateManager.openInstallPermissionSettings(context) }) {
                            Text("Permitir instalación")
                        }
                    } else {
                        Button(onClick = { UpdateManager.downloadAndInstall(context) }) {
                            Text("Descargar e instalar")
                        }
                    }
                }
                UpdatePhase.Checking, UpdatePhase.Downloading, UpdatePhase.Installing -> Unit
                else -> {
                    TextButton(onClick = { UpdateManager.check(context) }) {
                        Text("Comprobar de nuevo")
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        },
    )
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
        UpdatePhase.UpToDate -> Column {
            StatusText(
                text = buildString {
                    append("Tienes la última versión publicada")
                    state.latestVersion?.let { append(" (v$it)") }
                    append(". No hay actualizaciones disponibles.")
                },
                positive = true,
            )
        }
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
        UpdatePhase.Installing -> Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                StatusText(state.message ?: "Abriendo el instalador de Android…")
            }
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
    Column {
        Text(
            text = if (release.versionName.isNotBlank()) "Nueva versión ${release.versionLabel} disponible" else "Nueva versión disponible",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary,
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
        if (release.notes.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 190.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .verticalScroll(rememberScrollState())
                    .padding(10.dp),
            ) {
                Text(
                    text = release.notes.trim(),
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (permissionNeeded) {
            Spacer(Modifier.height(8.dp))
            StatusText(
                message ?: "Activa «Permitir desde esta fuente» para que Luma pueda instalar la actualización y vuelve aquí.",
                error = false,
            )
        }
        Spacer(Modifier.height(4.dp))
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
