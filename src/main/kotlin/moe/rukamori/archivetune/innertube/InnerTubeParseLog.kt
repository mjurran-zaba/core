/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.innertube

import moe.rukamori.archivetune.innertube.models.SectionListRenderer

/**
 * [VoidTune Patch: parser resilience logging (WP5, issue #16)]
 *
 * Core is a pure-JVM module with no Android logging dependency, so
 * parse diagnostics go through this pluggable sink instead of a
 * concrete logger. The app wires the sink to Timber in debug builds
 * only (see App.onCreate); with no sink installed every hook is a
 * no-op and production behavior is unchanged.
 *
 * Unknown-key JSON fields are discarded by the serializer before
 * dispatch, so an unrecognized future renderer arrives here as a
 * [SectionListRenderer.Content] with every known field null. The log
 * therefore records occurrence + context, never payload contents.
 * Continuation tokens are opaque credentials-adjacent strings: only
 * their length is ever logged.
 */
object InnerTubeParseLog {
    @Volatile
    var sink: ((String) -> Unit)? = null

    fun unknownSection(
        context: String,
        content: SectionListRenderer.Content,
    ) {
        val emit = sink ?: return
        if (isKnownSection(content)) return
        emit("Unknown section renderer dropped in $context (all known renderer fields null)")
    }

    fun repeatedContinuation(
        context: String,
        token: String,
    ) {
        sink?.invoke("Repeated continuation token in $context (token length=${token.length}); dropping it")
    }

    private fun isKnownSection(content: SectionListRenderer.Content): Boolean =
        content.musicCarouselShelfRenderer != null ||
            content.musicShelfRenderer != null ||
            content.musicCardShelfRenderer != null ||
            content.musicPlaylistShelfRenderer != null ||
            content.musicDescriptionShelfRenderer != null ||
            content.musicResponsiveHeaderRenderer != null ||
            content.musicEditablePlaylistDetailHeaderRenderer != null ||
            content.gridRenderer != null ||
            content.itemSectionRenderer != null ||
            content.continuationItemRenderer != null
}
