package zone.thewired.droid.core.nowplaying

import java.util.Base64

/** Builds the web address of what played from the IDs its player exposed; never from anything else. */
public object ListenLinks {
    /** The shape of a YouTube video ID. */
    private val YOUTUBE_ID = Regex("^[A-Za-z0-9_-]{11}$")

    /** The shape of a Spotify track or episode ID. */
    private val SPOTIFY_ID = Regex("^[0-9A-Za-z]{22}$")

    /** A YouTube thumbnail address; group 1 is the video ID. */
    private val YOUTUBE_THUMB = Regex("""^https?://i\d*\.ytimg\.com/vi(?:_webp)?/([A-Za-z0-9_-]{11})/""")

    /** What a YouTube video's address starts with. */
    private const val YOUTUBE = "https://www.youtube.com/watch?v="

    /** What a YouTube Music song's address starts with. */
    private const val YOUTUBE_MUSIC = "https://music.youtube.com/watch?v="

    /** What a Spotify track's address starts with. */
    private const val SPOTIFY_TRACK = "https://open.spotify.com/track/"

    /** What a Spotify episode's address starts with. */
    private const val SPOTIFY_EPISODE = "https://open.spotify.com/episode/"

    /** What a Spotify track URI starts with. */
    private const val SPOTIFY_TRACK_URI = "spotify:track:"

    /** What a Spotify episode URI starts with. */
    private const val SPOTIFY_EPISODE_URI = "spotify:episode:"

    /** What Metrolist's encoded media ID starts with. */
    private const val METROLIST_QUEUE = "auto:queue:"

    /** The number of characters base64 pads to a multiple of. */
    private const val BASE64_GROUP = 4

    /** SmartTube's packages, old and current. */
    private val SMART_TUBE =
        setOf(
            "com.liskovsoft.smarttubetv",
            "com.liskovsoft.smarttubetv.beta",
            "app.smarttube",
            "org.smarttube.beta",
            "org.smarttube.stable",
            "app.smarttube.fdroid",
        )

    /** The address of [track] as played by [player], or null when the player exposed nothing that names it. */
    public fun linkFor(
        track: RawTrack,
        player: String,
    ): String? = playerLink(track = track, player = player) ?: thumbnailLink(track.artUri)

    /** The address from the ID that [player] is known to expose, or null when it gave none. */
    private fun playerLink(
        track: RawTrack,
        player: String,
    ): String? =
        when (player) {
            "com.spotify.music" -> {
                spotifyLink(track)
            }

            in SMART_TUBE -> {
                videoLink(base = YOUTUBE, id = track.mediaId)
            }

            "com.github.libretube", "com.msob7y.namida" -> {
                videoLink(base = YOUTUBE, id = track.videoId)
            }

            "it.vfsfitvnm.vimusic" -> {
                videoLink(base = YOUTUBE, id = track.queueMediaId)
            }

            "com.metrolist.music" -> {
                metrolistLink(track.mediaId)
            }

            "com.malopieds.innertune", "com.anandnet.harmonymusic", "com.dd3boh.outertune" -> {
                videoLink(base = YOUTUBE_MUSIC, id = track.mediaId)
            }

            else -> {
                null
            }
        }

    /** [base] followed by [id], or null when [id] is not a YouTube video ID. */
    private fun videoLink(
        base: String,
        id: String,
    ): String? = if (YOUTUBE_ID.matches(id)) base + id else null

    /**
     * The address of Spotify's media ID. A bare ID may be a track or an episode; episodes have no album, so it
     * counts as a track only when there is one.
     */
    private fun spotifyLink(track: RawTrack): String? {
        val mediaId = track.mediaId
        return when {
            mediaId.startsWith(SPOTIFY_TRACK_URI) -> {
                spotifyAddress(base = SPOTIFY_TRACK, id = mediaId.removePrefix(SPOTIFY_TRACK_URI))
            }

            mediaId.startsWith(SPOTIFY_EPISODE_URI) -> {
                spotifyAddress(base = SPOTIFY_EPISODE, id = mediaId.removePrefix(SPOTIFY_EPISODE_URI))
            }

            track.album.isNotBlank() -> {
                spotifyAddress(base = SPOTIFY_TRACK, id = mediaId)
            }

            else -> {
                null
            }
        }
    }

    /** [base] followed by [id], or null when [id] is not a Spotify ID. */
    private fun spotifyAddress(
        base: String,
        id: String,
    ): String? = if (SPOTIFY_ID.matches(id)) base + id else null

    /** The address of Metrolist's [mediaId], a bare video ID or a queue entry ending in an encoded one. */
    private fun metrolistLink(mediaId: String): String? {
        val id = if (mediaId.startsWith(METROLIST_QUEUE)) decodeId(mediaId.substringAfterLast(':')) else mediaId
        return id?.let { videoLink(base = YOUTUBE_MUSIC, id = it) }
    }

    /** The text that [encoded] holds in URL-safe base64, padded or not, or null when it is not base64. */
    private fun decodeId(encoded: String): String? {
        val length = (encoded.length + BASE64_GROUP - 1) / BASE64_GROUP * BASE64_GROUP
        val padded = encoded.padEnd(length = length, padChar = '=')
        return runCatching { Base64.getUrlDecoder().decode(padded).decodeToString() }.getOrNull()
    }

    /** The address of the video whose thumbnail [art] is, or null when it is not a YouTube thumbnail. */
    private fun thumbnailLink(art: String): String? = YOUTUBE_THUMB.find(art)?.let { YOUTUBE + it.groupValues[1] }
}
