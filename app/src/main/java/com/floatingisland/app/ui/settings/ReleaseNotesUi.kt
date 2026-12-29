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
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.floatingisland.app.i18n.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.floatingisland.app.update.ReleaseNoteBlock
import com.floatingisland.app.update.ReleaseNotesParser
import com.floatingisland.app.update.RemoteRelease
import com.floatingisland.app.update.UpdateManager

/**
 * Shared Markdown-ish renderer for GitHub release notes: headings, indented bullets, numbered lists,
 * dividers, paragraphs and inline bold/code/links. Leading emojis/symbols in the notes are rendered in
 * a small icon chip so releases that bring icons show them cleanly.
 */
@Composable
fun ReleaseNotesView(
    notes: String,
    modifier: Modifier = Modifier,
) {
    val document = remember(notes) { ReleaseNotesParser.parse(notes) }
    val linkColor = MaterialTheme.colorScheme.primary
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        document.blocks.forEach { block ->
            when (block) {
                is ReleaseNoteBlock.Heading -> NoteHeading(block, linkColor)
                is ReleaseNoteBlock.Bullet -> NoteBullet(block, linkColor)
                is ReleaseNoteBlock.Numbered -> NoteNumbered(block, linkColor)
                is ReleaseNoteBlock.Paragraph -> NoteParagraph(block, linkColor)
                is ReleaseNoteBlock.Code -> NoteCode(block)
                ReleaseNoteBlock.Divider -> HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
        }
    }
}

@Composable
private fun NoteIconChip(icon: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(24.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = icon, fontSize = 13.sp, lineHeight = 15.sp)
    }
}

@Composable
private fun NoteHeading(block: ReleaseNoteBlock.Heading, linkColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        block.icon?.let { NoteIconChip(it) }
        Text(
            text = parseInlineNote(block.text, linkColor),
            style = TextStyle(
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = if (block.level <= 2) 15.5.sp else 14.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 20.sp,
            ),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun NoteBullet(block: ReleaseNoteBlock.Bullet, linkColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (block.indent * 12).dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        if (block.icon != null) {
            NoteIconChip(block.icon)
        } else {
            Box(
                modifier = Modifier
                    .padding(top = 7.dp, start = 7.dp, end = 7.dp)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)),
            )
        }
        Text(
            text = parseInlineNote(block.text, linkColor),
            style = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 20.sp,
            ),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun NoteNumbered(block: ReleaseNoteBlock.Numbered, linkColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        if (block.icon != null) {
            NoteIconChip(block.icon)
        } else {
            Text(
                text = block.marker,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 20.sp,
                ),
                modifier = Modifier.width(22.dp),
            )
        }
        Text(
            text = parseInlineNote(block.text, linkColor),
            style = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 20.sp,
            ),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun NoteParagraph(block: ReleaseNoteBlock.Paragraph, linkColor: Color) {
    if (block.icon != null) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            NoteIconChip(block.icon)
            Text(
                text = parseInlineNote(block.text, linkColor),
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 20.sp,
                ),
                modifier = Modifier.weight(1f),
            )
        }
    } else {
        Text(
            text = parseInlineNote(block.text, linkColor),
            style = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 20.sp,
            ),
        )
    }
}

@Composable
private fun NoteCode(block: ReleaseNoteBlock.Code) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        Text(
            text = block.text,
            style = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = 11.5.sp,
                lineHeight = 17.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
    }
}

private val INLINE_NOTE = Regex("""\*\*(.+?)\*\*|`(.+?)`|\[(.+?)]\((.+?)\)|_(.+?)_""")

/** Inline Markdown: **bold**, `code`, [label](url) and _italic_. */
fun parseInlineNote(text: String, linkColor: Color = Color.Unspecified): AnnotatedString {
    return buildAnnotatedString {
        var index = 0
        for (match in INLINE_NOTE.findAll(text)) {
            if (match.range.first > index) append(text.substring(index, match.range.first))
            val g = match.groupValues
            when {
                g[1].isNotEmpty() -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(g[1]) }
                g[2].isNotEmpty() -> withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.5.sp,
                        background = Color.White.copy(alpha = 0.08f),
                    )
                ) { append(g[2]) }
                g[3].isNotEmpty() -> withStyle(
                    SpanStyle(
                        color = linkColor,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = TextDecoration.Underline,
                    )
                ) { append(g[3]) }
                g[5].isNotEmpty() -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(g[5]) }
            }
            index = match.range.last + 1
        }
        if (index < text.length) append(text.substring(index))
    }
}

/** Post-update modal shown once on app open with the release notes of the newly installed version. */
@Composable
fun WhatsNewDialog(
    release: RemoteRelease,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .heightIn(min = 280.dp, max = 720.dp),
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
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Novedades de Luma",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                        Text(
                            text = buildString {
                                append("Versión ${release.versionLabel}")
                                if (release.publishedAt.length >= 10) append(" · ${release.publishedAt.take(10)}")
                            },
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
                    if (release.title.isNotBlank() && !release.title.equals("Luma ${release.versionName}", ignoreCase = true)) {
                        Text(
                            text = release.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(8.dp))
                    }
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
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (release.htmlUrl.startsWith("https://")) {
                        TextButton(onClick = { UpdateManager.openReleasePage(context, release.htmlUrl) }) {
                            Text("Ver en GitHub", fontSize = 12.5.sp)
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }
                    Button(onClick = onDismiss, shape = RoundedCornerShape(50)) {
                        Text("Entendido", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
