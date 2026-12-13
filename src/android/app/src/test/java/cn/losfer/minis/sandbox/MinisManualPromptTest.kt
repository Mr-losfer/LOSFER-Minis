package cn.losfer.minis.sandbox

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The bundled manual must be discoverable from the agent's system prompt. */
class MinisManualPromptTest {

    @Test
    fun `prompt line points to the installed manual`() {
        assertTrue(MinisManual.PROMPT_LINE.startsWith("Minis manual: /var/minis/docs/"))
        assertTrue(MinisManual.PROMPT_LINE.contains("rg -il '<keyword>' /var/minis/docs"))
        assertTrue(MinisManual.PROMPT_LINE.contains("rg -F '<text>' /var/minis/docs/errors"))
    }

    @Test
    fun `prompt line is inserted after the shared directory list`() {
        val source = java.io.File("src/main/java/cn/losfer/minis/ui/chat/ChatViewModel.kt").readText()
        val mounts = source.indexOf("  /var/minis/mounts/<name>/")
        assertTrue("mounts line not found", mounts >= 0)
        val next = source.substring(source.indexOf('\n', mounts) + 1).substringBefore('\n')
        assertEquals("\${cn.losfer.minis.sandbox.MinisManual.PROMPT_LINE}", next)
    }
}
