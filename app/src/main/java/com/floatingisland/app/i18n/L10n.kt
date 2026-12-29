package com.floatingisland.app.i18n

import android.content.Context
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text as MaterialText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/** Supported app languages; any other system language falls back to English. */
object AppLanguages {
    val SUPPORTED = listOf("en", "es", "fr", "pt")

    fun resolve(language: String?): String {
        val code = language?.lowercase(Locale.ROOT)?.substringBefore('-')?.substringBefore('_')
        return if (code != null && code in SUPPORTED) code else "en"
    }

    fun fromContext(context: Context): String {
        val locales = context.resources.configuration.locales
        val language = when {
            locales != null && !locales.isEmpty -> locales[0].language
            else -> Locale.getDefault().language
        }
        return resolve(language)
    }
}

/** Language selected for the current Compose composition (system language with English fallback). */
val LocalAppLanguage = compositionLocalOf { "en" }

/**
 * Runtime localization catalog loaded from `assets/i18n/<lang>.json`. The source catalog keys are the
 * literals used by the app (Spanish, with a handful of legacy English strings); values are translated
 * to the resolved app language. Supports exact strings and templates with `{0}`, `{1}` placeholders.
 */
object L10n {
    private val PLACEHOLDER = Regex("""\{\d+\}""")
    private data class CompiledTemplate(val regex: Regex, val groupOfPlaceholder: Map<Int, Int>, val translated: String)
    private data class Catalog(
        val exact: Map<String, String>,
        val exactLower: Map<String, String>,
        val templates: List<CompiledTemplate>,
    )

    private val cache = ConcurrentHashMap<String, Catalog>()

    private fun catalog(context: Context, language: String): Catalog =
        cache.getOrPut(language) { load(context.applicationContext, language) }

    private fun load(context: Context, language: String): Catalog {
        val json = runCatching {
            context.assets.open("i18n/$language.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrNull() ?: return Catalog(emptyMap(), emptyMap(), emptyList())
        val obj = runCatching { JSONObject(json) }.getOrNull() ?: return Catalog(emptyMap(), emptyMap(), emptyList())
        val exact = HashMap<String, String>(obj.length() * 2)
        val exactLower = HashMap<String, String>(obj.length() * 2)
        val templates = ArrayList<CompiledTemplate>()
        val it = obj.keys()
        while (it.hasNext()) {
            val key = it.next()
            val value = obj.optString(key, key)
            if (key.isEmpty()) continue
            if (PLACEHOLDER.containsMatchIn(key)) {
                val parts = tokenize(key)
                val regex = StringBuilder("^")
                val groupMap = HashMap<Int, Int>()
                var group = 1
                for (part in parts) {
                    val m = PLACEHOLDER_WHOLE.matchEntire(part)
                    if (m != null) {
                        val id = m.groupValues[1].toInt()
                        groupMap[id] = group++
                        regex.append("(.+?)")
                    } else if (part.isNotEmpty()) {
                        regex.append(Regex.escape(part))
                    }
                }
                regex.append("$")
                templates.add(CompiledTemplate(Regex(regex.toString()), groupMap, value))
            } else {
                exact[key] = value
                exactLower.putIfAbsent(key.lowercase(Locale.ROOT), value)
            }
        }
        templates.sortByDescending { it.regex.pattern.length }
        return Catalog(exact, exactLower, templates)
    }

    private val PLACEHOLDER_WHOLE = Regex("""^\{(\d+)\}$""")

    /** Splits [text] into literal pieces and `{n}` placeholder tokens (keeping the placeholders). */
    private fun tokenize(text: String): List<String> {
        val tokens = ArrayList<String>()
        var last = 0
        for (match in PLACEHOLDER.findAll(text)) {
            if (match.range.first > last) tokens.add(text.substring(last, match.range.first))
            tokens.add(match.value)
            last = match.range.last + 1
        }
        if (last < text.length) tokens.add(text.substring(last))
        return tokens
    }

    fun translate(context: Context, language: String, text: String): String {
        if (text.isEmpty()) return text
        val lang = AppLanguages.resolve(language)
        val cat = catalog(context, lang)
        cat.exact[text]?.let { return it }
        // Uppercase headings (SectionTitle applies .uppercase()) match their mixed-case source entry.
        cat.exactLower[text.lowercase(Locale.ROOT)]?.let { value ->
            return if (text == text.uppercase(Locale.ROOT) && text.any { it.isLetter() }) {
                value.uppercase(Locale.ROOT)
            } else {
                value
            }
        }
        for (template in cat.templates) {
            val match = template.regex.matchEntire(text) ?: continue
            val tokens = tokenize(template.translated)
            val out = StringBuilder()
            for (token in tokens) {
                val m = PLACEHOLDER_WHOLE.matchEntire(token)
                if (m != null) {
                    val placeholderId = m.groupValues[1].toInt()
                    val groupIndex = template.groupOfPlaceholder[placeholderId]
                    if (groupIndex != null) out.append(match.groupValues[groupIndex]) else out.append(token)
                } else {
                    out.append(token)
                }
            }
            return out.toString()
        }
        return text
    }

    /** Best language for non-Compose code (notifications, services): system locale with English fallback. */
    fun language(context: Context): String = AppLanguages.fromContext(context)

    /** Translate a source string using the current system language. */
    fun t(context: Context, text: String): String = translate(context, language(context), text)
}

/** Drop-in replacement for Material3 [MaterialText] that localizes every displayed String. */
@Composable
fun Text(
    text: String,
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    style: TextStyle = LocalTextStyle.current,
) {
    val context = LocalContext.current
    val language = LocalAppLanguage.current
    val localized = remember(language, text) { L10n.translate(context, language, text) }
    MaterialText(
        text = localized,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        onTextLayout = onTextLayout,
        style = style,
    )
}

@Composable
fun Text(
    text: AnnotatedString,
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    style: TextStyle = LocalTextStyle.current,
    inlineContent: Map<String, InlineTextContent> = emptyMap(),
) {
    MaterialText(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        onTextLayout = onTextLayout,
        style = style,
        inlineContent = inlineContent,
    )
}
