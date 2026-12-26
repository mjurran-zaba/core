/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.innertube.models

import java.net.URLDecoder

/**
 * How a single [moe.rukamori.archivetune.innertube.models.response.PlayerResponse.StreamingData.Format]
 * advertises its media location.
 *
 * This exists so callers can decide on a fallback client without string-matching
 * media URLs themselves: the `sabr=1` query parameter is parsed once, here, and
 * surfaced as a type. Detection is purely additive — nothing in core reads these
 * values, so the direct-URL playback path is unchanged.
 */
enum class StreamingProtocol {
    /** Plain, directly fetchable media URL (`url`). */
    DIRECT_URL,

    /** Media location only inside a cipher payload; requires deciphering first. */
    CIPHERED_URL,

    /** Server-side adaptive bitrate (SABR) location; not fetchable as a plain GET. */
    SABR,

    /** No usable media location in this format. */
    NONE,
    ;

    companion object {
        private const val SABR_PARAM = "sabr"
        private const val SABR_ENABLED = "1"

        /**
         * Classifies one streaming format.
         *
         * [url] wins when present; otherwise the `url` embedded in [signatureCipher] /
         * [cipher] (the `s&sp&url` payload) is inspected.
         */
        fun of(
            url: String?,
            signatureCipher: String? = null,
            cipher: String? = null,
        ): StreamingProtocol {
            val cipherPayload = sequenceOf(signatureCipher, cipher).firstOrNull { !it.isNullOrBlank() }
            val mediaUrl = url?.takeIf { it.isNotBlank() } ?: cipherPayload?.let(::embeddedUrl) ?: return NONE
            if (hasSabrParameter(mediaUrl)) return SABR
            return if (!url.isNullOrBlank()) DIRECT_URL else CIPHERED_URL
        }

        /** Extracts the `url` query parameter out of a `signatureCipher`/`cipher` payload. */
        private fun embeddedUrl(cipherPayload: String): String? =
            cipherPayload
                .split('&')
                .firstOrNull { it.startsWith("url=") }
                ?.removePrefix("url=")
                ?.takeIf { it.isNotBlank() }
                ?.let(::decodePercentEncoded)

        /** True when the media URL carries an enabled `sabr` query parameter. */
        private fun hasSabrParameter(mediaUrl: String): Boolean =
            sabrParameterEnabled(mediaUrl) || sabrParameterEnabled(decodePercentEncoded(mediaUrl))

        private fun sabrParameterEnabled(value: String): Boolean {
            val query = value.substringAfter('?', missingDelimiterValue = "")
            if (query.isEmpty()) return false
            return query.split('&').any { pair ->
                pair.substringBefore('=') == SABR_PARAM && pair.substringAfter('=', missingDelimiterValue = "") == SABR_ENABLED
            }
        }

        private fun decodePercentEncoded(value: String): String =
            if ('%' !in value && '+' !in value) {
                value
            } else {
                runCatching { URLDecoder.decode(value, "UTF-8") }.getOrDefault(value)
            }
    }
}
