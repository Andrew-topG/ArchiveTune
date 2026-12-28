/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.playback

import androidx.media3.common.PlaybackException

data class PlaybackFailure(
    val error: PlaybackException,
    val source: PlaybackFailureSource?,
    val trackTitle: String?,
    val trackArtists: String?,
)

sealed interface PlaybackFailureSource {
    data object YouTubeMusic : PlaybackFailureSource

    data class DirectLink(val host: String) : PlaybackFailureSource

    data object LocalFile : PlaybackFailureSource
}
