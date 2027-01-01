package com.floatingisland.app.ui.onboarding

import androidx.compose.foundation.background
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
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.floatingisland.app.i18n.Text
import com.floatingisland.app.onboarding.PermissionChecklistItem
import com.floatingisland.app.onboarding.PermissionChecklistUi
import com.floatingisland.app.onboarding.PermissionStep
import com.floatingisland.app.onboarding.permissionStepActionLabel
import com.floatingisland.app.onboarding.permissionStepDoneSubtitle
import com.floatingisland.app.onboarding.permissionStepIcon
import com.floatingisland.app.onboarding.permissionStepOptionalSubtitle
import com.floatingisland.app.onboarding.permissionStepPendingSubtitle
import com.floatingisland.app.onboarding.permissionStepTitle
import com.floatingisland.app.onboarding.rememberPermissionChecklist
import com.floatingisland.app.ui.brand.LumaMark

/**
 * First-run guided onboarding (N6): a short welcome followed by a live checklist of the three accesses
 * Luma needs. Each row opens the matching system screen/permission; the state refreshes on resume (when
 * coming back from Settings) and once all three are ready it offers launching the floating island.
 * Skip is always available and persists so the dialog does not reappear on every open.
 */
@Composable
fun OnboardingDialog(
    onDismiss: () -> Unit,
    onLaunchOverlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val permissions = rememberPermissionChecklist(context)
    var step by rememberSaveable { mutableIntStateOf(0) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .heightIn(max = 640.dp),
            shape = RoundedCornerShape(30.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 14.dp),
            ) {
                if (step == 0) {
                    WelcomeStep(onNext = { step = 1 }, onSkip = onDismiss)
                } else {
                    PermissionsStep(
                        permissions = permissions,
                        onDismiss = onDismiss,
                        onLaunchOverlay = onLaunchOverlay,
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeStep(onNext: () -> Unit, onSkip: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(scheme.primary.copy(alpha = 0.28f), Color.Transparent)
                    )
                ),
            contentAlignment = Alignment.Center,
        ) {
            LumaMark(size = 60.dp)
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Bienvenido a Luma",
            style = androidx.compose.ui.text.TextStyle(
                color = scheme.onSurface,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp,
            ),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Tu isla flotante necesita tres accesos para funcionar sobre cualquier app. Te acompañamos en dos pasos.",
            style = androidx.compose.ui.text.TextStyle(
                color = scheme.onSurfaceVariant,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.Medium,
            ),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            PermissionStep.entries.forEach { item ->
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(scheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = permissionStepIcon(item),
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(23.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(22.dp))
        Button(
            onClick = onNext,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(50),
        ) {
            Text("Comenzar", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }
        Spacer(Modifier.height(4.dp))
        TextButton(onClick = onSkip, modifier = Modifier.fillMaxWidth()) {
            Text("Omitir", fontSize = 13.sp)
        }
    }
}

@Composable
private fun PermissionsStep(
    permissions: PermissionChecklistUi,
    onDismiss: () -> Unit,
    onLaunchOverlay: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val checklist = permissions.checklist
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                text = "Permisos de Luma",
                style = androidx.compose.ui.text.TextStyle(
                    color = scheme.onSurface,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp,
                ),
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = "Activa los tres accesos y detectamos su estado en cuanto vuelvas de Ajustes.",
                style = androidx.compose.ui.text.TextStyle(
                    color = scheme.onSurfaceVariant,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )
        }
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(scheme.primary.copy(alpha = 0.16f))
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Text(
                text = "${checklist.doneCount} de ${checklist.requiredCount} listos",
                style = androidx.compose.ui.text.TextStyle(
                    color = scheme.primary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                maxLines = 1,
            )
        }
    }
    Spacer(Modifier.height(14.dp))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        checklist.items.forEach { item ->
            PermissionStepRow(item = item, onAction = { permissions.request(item.step) })
        }
    }
    if (checklist.completed) {
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Todo listo · ya puedes activar la isla flotante",
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = androidx.compose.ui.text.TextStyle(
                color = scheme.primary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
            ),
        )
    }
    Spacer(Modifier.height(16.dp))
    if (checklist.completed) {
        Button(
            onClick = onLaunchOverlay,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(50),
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Activar isla flotante sobre apps", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
        TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
            Text("Más tarde", fontSize = 13.sp)
        }
    } else {
        Button(
            onClick = { checklist.nextStep?.let { permissions.request(it) } },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(50),
        ) {
            Text("Continuar", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }
        TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
            Text("Omitir", fontSize = 13.sp)
        }
    }
}

@Composable
private fun PermissionStepRow(
    item: PermissionChecklistItem,
    onAction: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val done = item.done
    val subtitle = when {
        !item.required -> permissionStepOptionalSubtitle()
        done -> permissionStepDoneSubtitle(item.step)
        else -> permissionStepPendingSubtitle(item.step)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (done) scheme.primary.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.05f))
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (done) scheme.primary.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.07f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = permissionStepIcon(item.step),
                contentDescription = null,
                tint = if (done) scheme.primary else scheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = permissionStepTitle(item.step),
                style = androidx.compose.ui.text.TextStyle(
                    color = scheme.onSurface,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                maxLines = 1,
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = subtitle,
                style = androidx.compose.ui.text.TextStyle(
                    color = scheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        if (done) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(scheme.primary.copy(alpha = 0.16f))
                    .padding(horizontal = 9.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(13.dp),
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    text = if (item.required) "Listo" else "N/A",
                    style = androidx.compose.ui.text.TextStyle(
                        color = scheme.primary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    maxLines = 1,
                )
            }
        } else {
            Button(
                onClick = onAction,
                modifier = Modifier.height(34.dp),
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            ) {
                Text(
                    text = permissionStepActionLabel(item.step),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}
