package com.floatingisland.app.onboarding

import android.Manifest
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.floatingisland.app.FloatingIslandApp
import com.floatingisland.app.overlay.OverlayState

/** State + actions shared by the first-run onboarding dialog, Home and the Live permission checklist. */
data class PermissionChecklistUi(
    val status: PermissionStatus,
    val checklist: PermissionChecklistState,
    val request: (PermissionStep) -> Unit,
    val refresh: () -> Unit,
)

/**
 * Reads the real permission state and recomputes it whenever the app resumes (returning from a system
 * settings screen) or a runtime permission answer arrives. Reused by onboarding, Home and Live so all
 * three show the same state and open the same destinations.
 */
@Composable
fun rememberPermissionChecklist(context: Context): PermissionChecklistUi {
    val appContext = context.applicationContext
    val graph = remember(appContext) { (appContext as? FloatingIslandApp)?.graph }
    val lifecycleOwner = LocalLifecycleOwner.current
    var revision by remember { mutableStateOf(0) }
    var notificationRequests by remember { mutableStateOf(0) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        notificationRequests += 1
        graph?.refreshAccess()
        revision += 1
    }

    DisposableEffect(lifecycleOwner, appContext) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                graph?.refreshAccess()
                revision += 1
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(appContext) {
        graph?.refreshAccess()
        revision += 1
    }

    // Subscribe to the overlay flows so the checklist updates when the accessibility service connects
    // or the overlay is suspended/resumed, even before the next activity resume.
    val accessibilityRunning by OverlayState.accessibilityRunning.collectAsState()
    val accessibilityOverlayEnabled by OverlayState.accessibilityOverlayEnabled.collectAsState()

    val token = revision
    val status = PermissionStatus(
        overlayGranted = PermissionAccess.hasAccessibilityOverlay(appContext),
        notificationAccessGranted = PermissionAccess.hasNotificationAccess(appContext),
        notificationsGranted = PermissionAccess.hasNotificationPermission(appContext),
        notificationsRequired = PermissionAccess.notificationsRequired(),
    )
    val checklist = remember(
        token,
        accessibilityRunning,
        accessibilityOverlayEnabled,
        status.overlayGranted,
        status.notificationAccessGranted,
        status.notificationsGranted,
        status.notificationsRequired,
    ) {
        PermissionChecklist.evaluate(status)
    }

    val request: (PermissionStep) -> Unit = { step ->
        when (step) {
            PermissionStep.Overlay -> OverlayState.openAccessibilitySettings(appContext)
            PermissionStep.NotificationAccess -> PermissionAccess.openNotificationAccessSettings(appContext)
            PermissionStep.Notifications -> {
                if (PermissionAccess.notificationsRequired() && !PermissionAccess.hasNotificationPermission(appContext)) {
                    val a = PermissionAccess.findActivity(context)
                    val rationale = a != null && ActivityCompat.shouldShowRequestPermissionRationale(
                        a,
                        Manifest.permission.POST_NOTIFICATIONS,
                    )
                    if (notificationRequests > 0 && a != null && !rationale) {
                        // Permanently denied (or "don't ask again"): send the user to Luma's notification settings.
                        PermissionAccess.openAppNotificationSettings(appContext)
                    } else {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }
        }
    }

    return PermissionChecklistUi(
        status = status,
        checklist = checklist,
        request = request,
        refresh = {
            graph?.refreshAccess()
            revision += 1
        },
    )
}

internal fun permissionStepIcon(step: PermissionStep): ImageVector = when (step) {
    PermissionStep.Overlay -> Icons.Rounded.AccessibilityNew
    PermissionStep.NotificationAccess -> Icons.Rounded.Notifications
    PermissionStep.Notifications -> Icons.Rounded.NotificationsActive
}

internal fun permissionStepTitle(step: PermissionStep): String = when (step) {
    PermissionStep.Overlay -> "Overlay de accesibilidad"
    PermissionStep.NotificationAccess -> "Acceso a notificaciones"
    PermissionStep.Notifications -> "Permiso de notificaciones"
}

internal fun permissionStepPendingSubtitle(step: PermissionStep): String = when (step) {
    PermissionStep.Overlay -> "Dibuja la isla sobre apps y la barra de estado"
    PermissionStep.NotificationAccess -> "Lee notificaciones, mensajes y sesiones"
    PermissionStep.Notifications -> "Android 13+ · avisos, respuestas y pruebas"
}

internal fun permissionStepDoneSubtitle(step: PermissionStep): String = when (step) {
    PermissionStep.Overlay -> "Listo · barra de estado y pantalla de bloqueo"
    PermissionStep.NotificationAccess -> "Listo · escucha notificaciones y medios"
    PermissionStep.Notifications -> "Listo · Luma puede publicar avisos"
}

internal fun permissionStepOptionalSubtitle(): String = "No hace falta en esta versión de Android"

internal fun permissionStepActionLabel(step: PermissionStep): String = when (step) {
    PermissionStep.Overlay -> "Activar"
    PermissionStep.NotificationAccess -> "Habilitar"
    PermissionStep.Notifications -> "Permitir"
}
