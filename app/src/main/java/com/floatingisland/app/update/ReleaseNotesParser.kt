package com.floatingisland.app.update

/** Structured blocks of a GitHub release body rendered by the update dialogs. */
sealed interface ReleaseNoteBlock {
    data class Heading(val text: String, val level: Int, val icon: String? = null) : ReleaseNoteBlock
    data class Bullet(val text: String, val icon: String? = null, val indent: Int = 0) : ReleaseNoteBlock
    data class Numbered(val marker: String, val text: String, val icon: String? = null) : ReleaseNoteBlock
    data class Paragraph(val text: String, val icon: String? = null) : ReleaseNoteBlock
    data class Code(val text: String) : ReleaseNoteBlock
    data object Divider : ReleaseNoteBlock
}

data class ReleaseNotesDocument(val blocks: List<ReleaseNoteBlock>)

/**
 * Lightweight, line-oriented Markdown parser for GitHub release notes. It keeps the structure the in-app
 * update dialog needs (headings, bullets, numbered lists, paragraphs and dividers) and extracts a leading
 * emoji/symbol as an icon so notes that bring icons render them in a dedicated chip instead of inline text.
 */
object ReleaseNotesParser {

    private val HEADING = Regex("""^(#{1,6})\s+(.+?)\s*#*$""")
    private val BULLET = Regex("""^(\s*)[-*•]\s+(.+)$""")
    private val NUMBERED = Regex("""^(\s*)(\d+[.)])\s+(.+)$""")
    private val DIVIDER = Regex("""^(-{3,}|\*{3,}|_{3,})$""")
    private val CHECKBOX = Regex("""^\[([ xX])]\s+(.*)$""")

    fun parse(markdown: String): ReleaseNotesDocument {
        val blocks = ArrayList<ReleaseNoteBlock>()
        var inComment = false
        var inCode = false
        val codeLines = ArrayList<String>()

        fun flushCode() {
            if (codeLines.isNotEmpty()) {
                blocks.add(ReleaseNoteBlock.Code(codeLines.joinToString("\n").trimEnd()))
                codeLines.clear()
            }
        }

        for (rawLine in markdown.replace("\r\n", "\n").replace('\r', '\n').lines()) {
            val trimmed = rawLine.trim()
            if (trimmed.startsWith("```")) {
                if (inCode) {
                    inCode = false
                    flushCode()
                } else {
                    inCode = true
                    codeLines.clear()
                }
                continue
            }
            if (inCode) {
                codeLines.add(rawLine.trimEnd())
                continue
            }
            if (inComment) {
                if (trimmed.contains("-->")) inComment = false
                continue
            }
            if (trimmed.startsWith("<!--")) {
                if (!trimmed.contains("-->")) inComment = true
                continue
            }
            if (trimmed.isEmpty()) continue
            if (DIVIDER.matches(trimmed)) {
                blocks.add(ReleaseNoteBlock.Divider)
                continue
            }
            val heading = HEADING.matchEntire(trimmed)
            if (heading != null) {
                val (icon, rest) = splitLeadingIcon(heading.groupValues[2].trim())
                blocks.add(ReleaseNoteBlock.Heading(rest, heading.groupValues[1].length, icon))
                continue
            }
            val bullet = BULLET.matchEntire(rawLine.trimEnd())
            if (bullet != null) {
                val indent = (bullet.groupValues[1].length / 2).coerceAtMost(3)
                var content = bullet.groupValues[2].trim()
                var forcedIcon: String? = null
                CHECKBOX.matchEntire(content)?.let { box ->
                    forcedIcon = if (box.groupValues[1].equals("x", ignoreCase = true)) "☑" else "☐"
                    content = box.groupValues[2].trim()
                }
                val (icon, rest) = splitLeadingIcon(content)
                blocks.add(ReleaseNoteBlock.Bullet(rest, forcedIcon ?: icon, indent))
                continue
            }
            val numbered = NUMBERED.matchEntire(rawLine.trimEnd())
            if (numbered != null) {
                val (icon, rest) = splitLeadingIcon(numbered.groupValues[3].trim())
                blocks.add(ReleaseNoteBlock.Numbered(numbered.groupValues[2], rest, icon))
                continue
            }
            // Release notes are usually one logical item per line (metadata lines, short paragraphs):
            // keep every source line as its own block instead of collapsing everything into one paragraph.
            val (icon, rest) = splitLeadingIcon(trimmed)
            blocks.add(ReleaseNoteBlock.Paragraph(rest, icon))
        }
        if (inCode) flushCode()
        return ReleaseNotesDocument(blocks)
    }

    /**
     * Splits a leading emoji/symbol cluster from [text] ("✨ Mejora" -> "✨" to "Mejora").
     * Text that starts with a regular letter/number/punctuation keeps a null icon.
     */
    fun splitLeadingIcon(text: String): Pair<String?, String> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null to ""
        var pos = 0
        while (pos < trimmed.length) {
            val cp = trimmed.codePointAt(pos)
            if (!isIconCodePoint(cp)) {
                if (pos == 0) return null to trimmed
                break
            }
            pos += Character.charCount(cp)
            // Absorb modifiers that belong to the same emoji: variation selectors, ZWJ sequences,
            // skin tones and keycap combining marks.
            while (pos < trimmed.length) {
                val next = trimmed.codePointAt(pos)
                if (isModifier(next)) {
                    pos += Character.charCount(next)
                } else if (next == 0x200D && pos + Character.charCount(next) < trimmed.length) {
                    pos += Character.charCount(next)
                    val joined = trimmed.codePointAt(pos)
                    pos += Character.charCount(joined)
                } else {
                    break
                }
            }
            // Stop at whitespace; otherwise keep scanning only while the next code point is also an icon.
            if (pos < trimmed.length && !trimmed[pos].isWhitespace()) {
                val next = trimmed.codePointAt(pos)
                if (!isIconCodePoint(next)) break
            } else {
                break
            }
        }
        if (pos == 0) return null to trimmed
        // Require whitespace or end after the cluster so "C++" or "1." are never mistaken for icons.
        if (pos < trimmed.length && !trimmed[pos].isWhitespace()) return null to trimmed
        val icon = trimmed.substring(0, pos).trim()
        val rest = trimmed.substring(pos).trimStart()
        return if (icon.isEmpty()) null to trimmed else icon to rest
    }

    private fun isIconCodePoint(cp: Int): Boolean =
        cp in 0x1F000..0x1FAFF ||
            cp in 0x2600..0x27BF ||
            cp in 0x2B00..0x2BFF ||
            cp in 0x2300..0x23FF ||
            cp in 0x25A0..0x25FF ||
            cp in 0x2190..0x21FF ||
            cp == 0x2B50 || cp == 0x2B55 || cp == 0x2705 || cp == 0x274C

    private fun isModifier(cp: Int): Boolean =
        cp == 0xFE0F || cp == 0xFE0E || cp == 0x20E3 || cp in 0x1F3FB..0x1F3FF
}
