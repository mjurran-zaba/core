/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.innertube.models.response

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import moe.rukamori.archivetune.innertube.models.StreamingProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * SABR awareness on [PlayerResponse.StreamingData].
 *
 * The fixtures below are hand-written and sanitized: no real media URL, video id,
 * signature or credential appears in them (host is `media.invalid`, every id is a
 * placeholder). They encode only the *shapes* the parser must tolerate — `sabr=1`
 * inside a media URL, SABR inside a cipher payload, a SABR endpoint alongside
 * direct URLs — so these tests pin the typed signal and the null-safety of the
 * direct-URL path. They do not prove any live payload.
 */
class PlayerResponseSabrTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }

    @Test
    fun `direct URL response carries no SABR signal`() {
        val streamingData = requireNotNull(json.decodeFromString<PlayerResponse>(playerResponse(DIRECT_URL_FORMAT)).streamingData)
        val format = streamingData.adaptiveFormats.single()
        assertEquals(StreamingProtocol.DIRECT_URL, format.streamingProtocol)
        assertFalse(format.isSabr)
        assertFalse(streamingData.hasSabrSignal)
        assertFalse(streamingData.isSabrOnly)
        assertNull(streamingData.serverAbrStreamingUrl)
    }

    @Test
    fun `SABR-only response is reported as SABR-only`() {
        val streamingData = requireNotNull(json.decodeFromString<PlayerResponse>(playerResponse(SABR_URL_FORMAT)).streamingData)
        assertTrue(streamingData.adaptiveFormats.single().isSabr)
        assertTrue(streamingData.hasSabrSignal)
        assertTrue(streamingData.isSabrOnly)
    }

    @Test
    fun `cipher payload with an encoded sabr parameter is reported as SABR`() {
        val streamingData = requireNotNull(json.decodeFromString<PlayerResponse>(playerResponse(CIPHERED_SABR_FORMAT)).streamingData)
        assertEquals(StreamingProtocol.SABR, streamingData.adaptiveFormats.single().streamingProtocol)
        assertTrue(streamingData.isSabrOnly)
    }

    @Test
    fun `advertised SABR endpoint keeps the direct URL path usable`() {
        val streamingData =
            requireNotNull(
                json
                    .decodeFromString<PlayerResponse>(playerResponse(DIRECT_URL_FORMAT, serverAbrStreamingUrl = SABR_ENDPOINT))
                    .streamingData,
            )
        assertEquals(SABR_ENDPOINT, streamingData.serverAbrStreamingUrl)
        assertTrue(streamingData.hasSabrSignal)
        assertFalse(streamingData.isSabrOnly)
        assertEquals(StreamingProtocol.DIRECT_URL, streamingData.adaptiveFormats.single().streamingProtocol)
    }

    @Test
    fun `response without streamingData stays null`() {
        val response =
            json.decodeFromString<PlayerResponse>(
                """
                {
                  "responseContext": { "visitorData": "sanitized-visitor", "serviceTrackingParams": [] },
                  "playabilityStatus": { "status": "ERROR", "reason": "sanitized reason" }
                }
                """.trimIndent(),
            )

        assertNull(response.streamingData)
    }

    private companion object {
        private const val SABR_ENDPOINT = "https://media.invalid/videoplayback?sabr=1&ump=1"

        private const val DIRECT_URL_FORMAT =
            """
            {
              "itag": 251,
              "url": "https://media.invalid/videoplayback?expire=1700000000&itag=251&mime=audio%2Fwebm&id=o-sanitized",
              "mimeType": "audio/webm; codecs=\"opus\"",
              "bitrate": 128000,
              "width": null,
              "height": null,
              "contentLength": 3200000,
              "quality": "tiny",
              "fps": null,
              "qualityLabel": null,
              "averageBitrate": 130000,
              "audioQuality": "AUDIO_QUALITY_MEDIUM",
              "approxDurationMs": "200000",
              "audioSampleRate": 48000,
              "audioChannels": 2,
              "loudnessDb": null,
              "lastModified": 1700000000000000,
              "signatureCipher": null,
              "cipher": null
            }
            """

        private const val SABR_URL_FORMAT =
            """
            {
              "itag": 251,
              "url": "https://media.invalid/videoplayback?expire=1700000000&itag=251&sabr=1&id=o-sanitized",
              "mimeType": "audio/webm; codecs=\"opus\"",
              "bitrate": 128000,
              "width": null,
              "height": null,
              "contentLength": 3200000,
              "quality": "tiny",
              "fps": null,
              "qualityLabel": null,
              "averageBitrate": 130000,
              "audioQuality": "AUDIO_QUALITY_MEDIUM",
              "approxDurationMs": "200000",
              "audioSampleRate": 48000,
              "audioChannels": 2,
              "loudnessDb": null,
              "lastModified": 1700000000000000,
              "signatureCipher": null,
              "cipher": null
            }
            """

        private const val CIPHERED_SABR_FORMAT =
            """
            {
              "itag": 251,
              "url": null,
              "mimeType": "audio/webm; codecs=\"opus\"",
              "bitrate": 128000,
              "width": null,
              "height": null,
              "contentLength": 3200000,
              "quality": "tiny",
              "fps": null,
              "qualityLabel": null,
              "averageBitrate": 130000,
              "audioQuality": "AUDIO_QUALITY_MEDIUM",
              "approxDurationMs": "200000",
              "audioSampleRate": 48000,
              "audioChannels": 2,
              "loudnessDb": null,
              "lastModified": 1700000000000000,
              "signatureCipher": "s=sanitized-signature&sp=sig&url=https%3A%2F%2Fmedia.invalid%2Fvideoplayback%3Fexpire%3D1700000000%26sabr%3D1%26id%3Do-sanitized",
              "cipher": null
            }
            """

        /** Minimal player response envelope around one adaptive format. */
        private fun playerResponse(
            format: String,
            serverAbrStreamingUrl: String? = null,
        ): String {
            val abrEndpoint =
                if (serverAbrStreamingUrl == null) {
                    ""
                } else {
                    """"serverAbrStreamingUrl": "$serverAbrStreamingUrl","""
                }
            return """
                {
                  "responseContext": { "visitorData": "sanitized-visitor", "serviceTrackingParams": [] },
                  "playabilityStatus": { "status": "OK", "reason": null },
                  "streamingData": {
                    "formats": [],
                    $abrEndpoint
                    "adaptiveFormats": [$format],
                    "expiresInSeconds": 21540
                  },
                  "playerConfig": null,
                  "videoDetails": null,
                  "playbackTracking": null
                }
                """.trimIndent()
        }
    }
}
