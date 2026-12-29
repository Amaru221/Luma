package com.floatingisland.app.ui.reply

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.floatingisland.app.i18n.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.floatingisland.app.FloatingIslandApp
import com.floatingisland.app.events.ReplyKit
import com.floatingisland.app.events.ReplySpec
import com.floatingisland.app.overlay.OverlayState
import com.floatingisland.app.ui.island.AvatarBubble
import com.floatingisland.app.ui.theme.FloatingIslandTheme
import kotlinx.coroutines.delay

/**
 * Translucent quick-reply surface for a notification's RemoteInput action (N1 — inline reply).
 *
 * The overlay hides while this activity is visible ([OverlayState.setReplySurfaceVisible]) so the sheet
 * sits above everything and the IME can focus the field (the overlay window itself is NOT_FOCUSABLE).
 * On send the RemoteInput result is delivered through [com.floatingisland.app.events.AppGraph] and the
 * activity finishes; the overlay comes back and shows the "Reply sent" feedback pulse.
 */
class ReplyActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        OverlayState.setReplySurfaceVisible(true)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val packageName = intent.getStringExtra(EXTRA_PACKAGE).orEmpty()
        val actionId = intent.getStringExtra(EXTRA_ACTION_ID).orEmpty()
        val sender = intent.getStringExtra(EXTRA_SENDER).orEmpty()
        val message = intent.getStringExtra(EXTRA_MESSAGE).orEmpty()
        val appLabel = intent.getStringExtra(EXTRA_APP_LABEL).orEmpty()
        val graph = (application as? FloatingIslandApp)?.graph
        val spec = graph?.replySpec(packageName, actionId)
        if (graph == null || packageName.isEmpty() || actionId.isEmpty() || spec == null) {
            finish()
            return
        }
        setContent {
            FloatingIslandTheme {
                BackHandler { finish() }
                ReplySheet(
                    sender = sender.ifBlank { "notification" },
                    appLabel = appLabel,
                    message = message,
                    spec = spec,
                    onSend = { text ->
                        graph.sendReply(packageName, actionId, text)
                        finish()
                    },
                    onCancel = { finish() },
                )
            }
        }
    }

    override fun onDestroy() {
        OverlayState.setReplySurfaceVisible(false)
        super.onDestroy()
    }

    companion object {
        const val EXTRA_PACKAGE = "extra_package"
        const val EXTRA_ACTION_ID = "extra_action_id"
        const val EXTRA_SENDER = "extra_sender"
        const val EXTRA_MESSAGE = "extra_message"
        const val EXTRA_APP_LABEL = "extra_app_label"
    }
}

/** Opens the reply sheet for [actionId] of the notification group [packageName]. */
object ReplySurface {
    fun open(context: Context, packageName: String, actionId: String, sender: String, message: String, appLabel: String) {
        val intent = Intent(context, ReplyActivity::class.java).apply {
            // Own task (taskAffinity="" + MULTIPLE_TASK): finishing the reply returns to whatever was on
            // screen (launcher / other app) instead of resuming MainActivity, so the overlay resumes
            // with the "Reply sent" pulse right away.
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
            putExtra(ReplyActivity.EXTRA_PACKAGE, packageName)
            putExtra(ReplyActivity.EXTRA_ACTION_ID, actionId)
            putExtra(ReplyActivity.EXTRA_SENDER, sender)
            putExtra(ReplyActivity.EXTRA_MESSAGE, message)
            putExtra(ReplyActivity.EXTRA_APP_LABEL, appLabel)
        }
        runCatching { context.startActivity(intent) }
    }
}

@Composable
private fun ReplySheet(
    sender: String,
    appLabel: String,
    message: String,
    spec: ReplySpec,
    onSend: (String) -> Unit,
    onCancel: () -> Unit,
) {
    var text by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val canSend = text.isNotBlank() && (spec.allowFreeFormInput || text in spec.choices)
    LaunchedEffect(Unit) {
        delay(120)
        runCatching { focusRequester.requestFocus() }
        keyboard?.show()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onCancel() },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 12.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarBubble(
                    text = sender.take(1).uppercase(),
                    accent = MaterialTheme.colorScheme.primary,
                    size = 34.dp,
                    fontSize = 14.sp,
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Reply to $sender",
                        style = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (appLabel.isNotBlank()) {
                        Text(
                            text = appLabel,
                            style = TextStyle(color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.Medium),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(onClick = onCancel) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cancel reply", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (message.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = message,
                    style = TextStyle(color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.5.sp, lineHeight = 17.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (spec.choices.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    spec.choices.take(4).forEach { choice ->
                        FilterChip(
                            selected = text == choice,
                            onClick = { text = choice },
                            label = { Text(choice, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { value ->
                    text = if (spec.allowFreeFormInput) value.take(ReplyKit.MAX_REPLY_LENGTH) else value
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                placeholder = { Text(spec.hint ?: "Write a reply…") },
                enabled = spec.allowFreeFormInput,
                maxLines = 3,
                shape = RoundedCornerShape(20.dp),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Send,
                ),
                keyboardActions = KeyboardActions(onSend = { if (canSend) onSend(text) }),
            )
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        keyboard?.hide()
                        onSend(text)
                    },
                    enabled = canSend,
                    modifier = Modifier.weight(1.4f).height(46.dp),
                    shape = RoundedCornerShape(50),
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Send", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
