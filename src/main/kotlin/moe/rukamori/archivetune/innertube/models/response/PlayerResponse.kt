/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.innertube.models.response

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import moe.rukamori.archivetune.innertube.models.ResponseContext
import moe.rukamori.archivetune.innertube.models.StreamingProtocol
import moe.rukamori.archivetune.innertube.models.Thumbnails

/**
 * PlayerResponse with [moe.rukamori.archivetune.innertube.models.YouTubeClient.WEB_REMIX] client
 */
@Serializable
data class PlayerResponse(
    val responseContext: ResponseContext,
    val playabilityStatus: PlayabilityStatus,
    val playerConfig: PlayerConfig?,
    val streamingData: StreamingData?,
    val videoDetails: VideoDetails?,
    @SerialName("playbackTracking")
    val playbackTracking: PlaybackTracking?,
) {
    @Serializable
    data class PlayabilityStatus(
        val status: String,
        val reason: String?,
    )

    @Serializable
    data class PlayerConfig(
        val audioConfig: AudioConfig,
    ) {
        @Serializable
        data class AudioConfig(
            val loudnessDb: Double?,
            val perceptualLoudnessDb: Double?,
        )
    }

    @Serializable
    data class StreamingData(
        val formats: List<Format>?,
        val adaptiveFormats: List<Format>,
        val expiresInSeconds: Int? = null,
        /**
         * SABR (server-side adaptive bitrate / UMP) delivery endpoint, when the
         * client used for this response is served by SABR.
         *
         * PROPOSAL / unverified: the key name follows the player-response shape
         * observed by other InnerTube clients, but no capture from this repo has
         * confirmed it. It is optional, so a missing or misnamed key simply stays
         * null — [hasSabrSignal] and [isSabrOnly] remain correct from the formats
         * alone. Confirm on a real device before relying on this property.
         */
        @SerialName("serverAbrStreamingUrl")
        val serverAbrStreamingUrl: String? = null,
    ) {
        /** Every format in the response, progressive and adaptive. */
        val allFormats: List<Format>
            get() = formats.orEmpty() + adaptiveFormats

        /**
         * True when this response is served over SABR: either the response
         * advertises a SABR endpoint, or at least one format's media location
         * carries an enabled `sabr` parameter.
         */
        val hasSabrSignal: Boolean
            get() = serverAbrStreamingUrl != null || allFormats.any { it.streamingProtocol == StreamingProtocol.SABR }

        /**
         * True when nothing in this response can be fetched as a plain or
         * ciphered URL, i.e. a fallback client is required for playback.
         */
        val isSabrOnly: Boolean
            get() =
                allFormats.any { it.streamingProtocol == StreamingProtocol.SABR } &&
                    allFormats.none {
                        it.streamingProtocol == StreamingProtocol.DIRECT_URL ||
                            it.streamingProtocol == StreamingProtocol.CIPHERED_URL
                    }

        @Serializable
        data class Format(
            val itag: Int,
            val url: String?,
            val mimeType: String,
            val bitrate: Int,
            val width: Int?,
            val height: Int?,
            val contentLength: Long?,
            val quality: String,
            val fps: Int?,
            val qualityLabel: String?,
            val averageBitrate: Int?,
            val audioQuality: String?,
            val approxDurationMs: String?,
            val audioSampleRate: Int?,
            val audioChannels: Int?,
            val loudnessDb: Double?,
            val lastModified: Long?,
            val signatureCipher: String?,
            val cipher: String?,
        ) {
            val isAudio: Boolean
                get() = width == null

            /**
             * How this format advertises its media location, with the `sabr`
             * query parameter resolved into a type instead of a string match.
             */
            val streamingProtocol: StreamingProtocol
                get() = StreamingProtocol.of(url, signatureCipher, cipher)

            /** True when this format is delivered over SABR. */
            val isSabr: Boolean
                get() = streamingProtocol == StreamingProtocol.SABR
        }
    }

    @Serializable
    data class VideoDetails(
        val videoId: String? = null,
        val title: String? = null,
        val author: String? = null,
        val channelId: String? = null,
        val lengthSeconds: String? = null,
        val musicVideoType: String? = null,
        val viewCount: String? = null,
        val thumbnail: Thumbnails? = null,
    )

    @Serializable
    data class PlaybackTracking(
        @SerialName("videostatsPlaybackUrl")
        val videostatsPlaybackUrl: VideostatsPlaybackUrl?,
        @SerialName("videostatsWatchtimeUrl")
        val videostatsWatchtimeUrl: VideostatsWatchtimeUrl?,
        @SerialName("atrUrl")
        val atrUrl: AtrUrl?,
    ) {
        @Serializable
        data class VideostatsPlaybackUrl(
            @SerialName("baseUrl")
            val baseUrl: String?,
        )

        @Serializable
        data class VideostatsWatchtimeUrl(
            @SerialName("baseUrl")
            val baseUrl: String?,
        )

        @Serializable
        data class AtrUrl(
            @SerialName("baseUrl")
            val baseUrl: String?,
        )
    }
}
