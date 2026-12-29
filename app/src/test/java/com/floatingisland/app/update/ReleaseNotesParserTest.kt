package com.floatingisland.app.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseNotesParserTest {

    @Test
    fun `parses headings, bullets with emoji icons, numbered lists, paragraphs and dividers`() {
        val markdown = """
            ## ✨ Novedades
            - 🎨 Rediseño del diálogo de actualización
            - **R54** Bloqueo corregido
              - [x] Tarea completada
              - [ ] Tarea pendiente
            1. 📱 Primer paso
            ---
            Texto suelto con **negrita** y `code`.
        """.trimIndent()
        val blocks = ReleaseNotesParser.parse(markdown).blocks
        assertEquals(ReleaseNoteBlock.Heading("Novedades", 2, "✨"), blocks[0])
        assertEquals(ReleaseNoteBlock.Bullet("Rediseño del diálogo de actualización", "🎨", 0), blocks[1])
        assertEquals(ReleaseNoteBlock.Bullet("**R54** Bloqueo corregido", null, 0), blocks[2])
        assertEquals(ReleaseNoteBlock.Bullet("Tarea completada", "☑", 1), blocks[3])
        assertEquals(ReleaseNoteBlock.Bullet("Tarea pendiente", "☐", 1), blocks[4])
        assertEquals(ReleaseNoteBlock.Numbered("1.", "Primer paso", "📱"), blocks[5])
        assertEquals(ReleaseNoteBlock.Divider, blocks[6])
        assertEquals(ReleaseNoteBlock.Paragraph("Texto suelto con **negrita** y `code`.", null), blocks[7])
    }

    @Test
    fun `splitLeadingIcon keeps regular text intact and extracts emoji clusters`() {
        assertEquals("✨" to "Nuevo", ReleaseNotesParser.splitLeadingIcon("✨ Nuevo"))
        assertEquals("🎨" to "Color", ReleaseNotesParser.splitLeadingIcon("🎨 Color"))
        assertNull(ReleaseNotesParser.splitLeadingIcon("C++ 20").first)
        assertNull(ReleaseNotesParser.splitLeadingIcon("1. Primero").first)
        assertNull(ReleaseNotesParser.splitLeadingIcon("Texto normal").first)
        // Text without whitespace after the emoji is not mistaken for an icon chip.
        assertNull(ReleaseNotesParser.splitLeadingIcon("✨Aviso").first)
    }

    @Test
    fun `fenced code blocks become a Code block without the fence markers`() {
        val blocks = ReleaseNotesParser.parse("Before\n```powershell\n.\\gradlew.bat :app:assembleRelease\n```\nAfter").blocks
        assertEquals(ReleaseNoteBlock.Paragraph("Before", null), blocks[0])
        assertEquals(ReleaseNoteBlock.Code(".\\gradlew.bat :app:assembleRelease"), blocks[1])
        assertEquals(ReleaseNoteBlock.Paragraph("After", null), blocks[2])
    }

    @Test
    fun `whats new gate only fires on a real upgrade and never on clean install`() {
        assertFalse(UpdateTracker.shouldShowWhatsNew(lastSeenVersionCode = 0, currentVersionCode = 14))
        assertFalse(UpdateTracker.shouldShowWhatsNew(lastSeenVersionCode = 14, currentVersionCode = 14))
        assertFalse(UpdateTracker.shouldShowWhatsNew(lastSeenVersionCode = 15, currentVersionCode = 14))
        assertTrue(UpdateTracker.shouldShowWhatsNew(lastSeenVersionCode = 13, currentVersionCode = 14))
        // Updating from a version without the pref: timestamps differ on an update, almost equal on install.
        assertTrue(UpdateTracker.looksLikeUpdate(firstInstallTime = 1_000_000L, lastUpdateTime = 1_000_000L + 86_400_000L))
        assertFalse(UpdateTracker.looksLikeUpdate(firstInstallTime = 1_000_000L, lastUpdateTime = 1_000_000L + 500L))
        assertFalse(UpdateTracker.looksLikeUpdate(firstInstallTime = 0L, lastUpdateTime = 1_000_000L))
    }
}
