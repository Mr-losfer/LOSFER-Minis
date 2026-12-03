package cn.losfer.minis.sandbox.offload

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [UPSTREAM 0-beta-build48] "Fixed uploaded files losing their names: Chinese,
 * Japanese and Korean characters, spaces and emoji in a file name were
 * replaced with underscores." We implement the same guarantee for files
 * exported into a chat's workspace, plus Uyghur (our default UI language).
 */
class DisplayFileNameTest {

    @Test
    fun `CJK characters survive`() {
        assertEquals("报告 2026.pdf", sanitizeDisplayFileName("报告 2026.pdf"))
        assertEquals("写真_2026.jpg", sanitizeDisplayFileName("写真_2026.jpg"))
        assertEquals("보고서.txt", sanitizeDisplayFileName("보고서.txt"))
    }

    @Test
    fun `Uyghur and Arabic names survive`() {
        assertEquals("دوكلات 2026.txt", sanitizeDisplayFileName("دوكلات 2026.txt"))
        assertEquals("تەرجىمە قىلىنغان ھۆججەت.md", sanitizeDisplayFileName("تەرجىمە قىلىنغان ھۆججەت.md"))
    }

    @Test
    fun `spaces and emoji survive`() {
        assertEquals("trip photo 🌄.jpg", sanitizeDisplayFileName("trip photo 🌄.jpg"))
        val got = sanitizeDisplayFileName("a😀b.png")
        assertEquals("a😀b.png", got)
        // Never split a surrogate pair.
        assertFalse(got.contains('\uFFFD'))
    }

    @Test
    fun `path separators and control characters are replaced`() {
        assertEquals("a_b.txt", sanitizeDisplayFileName("a/b.txt"))
        assertEquals("a_b.txt", sanitizeDisplayFileName("a\\b.txt"))
        assertEquals("a_b.txt", sanitizeDisplayFileName("a\u0000b.txt"))
        assertEquals("a_b.txt", sanitizeDisplayFileName("a\nb.txt"))
    }

    @Test
    fun `leading and trailing dots and spaces are trimmed`() {
        assertEquals("note.txt", sanitizeDisplayFileName("  note.txt  "))
        assertEquals("note", sanitizeDisplayFileName("...note..."))
    }

    @Test
    fun `an all-unsafe name falls back to file`() {
        assertEquals("file", sanitizeDisplayFileName("///"))
        assertEquals("file", sanitizeDisplayFileName(""))
    }

    @Test
    fun `length cap counts code points not UTF-16 units`() {
        val emojiName = "🌄".repeat(70) + ".jpg"
        val got = sanitizeDisplayFileName(emojiName)
        assertEquals(64, got.codePointCount(0, got.length))
        // The cut must land on a code point boundary: every high surrogate
        // is still paired with its low surrogate (no half emoji).
        var i = 0
        while (i < got.length) {
            val ch = got[i]
            if (Character.isHighSurrogate(ch)) {
                assertTrue(i + 1 < got.length && Character.isLowSurrogate(got[i + 1]))
                i += 2
            } else {
                assertFalse(Character.isLowSurrogate(ch))
                i++
            }
        }
    }

    @Test
    fun `plain ASCII names are unchanged`() {
        assertEquals("photo_2026-12-04.jpg", sanitizeDisplayFileName("photo_2026-12-04.jpg"))
    }
}
