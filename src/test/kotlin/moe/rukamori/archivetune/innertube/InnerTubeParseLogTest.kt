/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.innertube

import moe.rukamori.archivetune.innertube.models.MusicShelfRenderer
import moe.rukamori.archivetune.innertube.models.SectionListRenderer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Contract tests for [InnerTubeParseLog]: the hooks must be silent by default,
 * must never leak continuation tokens, and must only report sections whose
 * known renderer fields are all null.
 */
class InnerTubeParseLogTest {
    @After
    fun tearDown() {
        InnerTubeParseLog.sink = null
    }

    @Test
    fun `no sink installed means hooks are no-ops`() {
        InnerTubeParseLog.sink = null
        val unknown = SectionListRenderer.Content()

        InnerTubeParseLog.unknownSection("searchSummary", unknown)
        InnerTubeParseLog.repeatedContinuation("searchContinuation", "opaque-token")

        assertNull(InnerTubeParseLog.sink)
    }

    @Test
    fun `section with every known renderer null is reported with its context`() {
        val messages = mutableListOf<String>()
        InnerTubeParseLog.sink = { messages += it }

        InnerTubeParseLog.unknownSection("BrowseResult.sections", SectionListRenderer.Content())

        assertEquals(1, messages.size)
        assertTrue(messages.single().contains("BrowseResult.sections"))
    }

    @Test
    fun `section with a known renderer is not reported`() {
        val messages = mutableListOf<String>()
        InnerTubeParseLog.sink = { messages += it }

        InnerTubeParseLog.unknownSection(
            "home",
            SectionListRenderer.Content(musicShelfRenderer = MusicShelfRenderer()),
        )

        assertEquals(0, messages.size)
    }

    @Test
    fun `repeated continuation is reported by token length only`() {
        val messages = mutableListOf<String>()
        InnerTubeParseLog.sink = { messages += it }
        val token = "CBQSC_OPAQUE_CONTINUATION_TOKEN_0123456789"

        InnerTubeParseLog.repeatedContinuation("browseContinuation", token)

        val message = messages.single()
        assertTrue(message.contains("browseContinuation"))
        assertTrue(message.contains("length=${token.length}"))
        assertTrue(!message.contains(token))
    }
}
