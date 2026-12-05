package zone.thewired.droid.core.nowplaying

import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals

/** The links [ListenLinks] builds, app by app. */
class ListenLinksTest {
    /** A YouTube video ID. */
    private val video = "dQw4w9WgXcQ"

    /** A Spotify ID. */
    private val spotify = "6rqhFgbbKwnb9MLmUQDhG6"

    /** The YouTube address of [video]. */
    private val youTube = "https://www.youtube.com/watch?v=$video"

    /** The YouTube Music address of [video]. */
    private val youTubeMusic = "https://music.youtube.com/watch?v=$video"

    /** A track with nothing but a title. */
    private val bare = RawTrack(title = "Duvet")

    /** Asserts each of [cases], a track and the link [player] gives it. */
    private fun assertLinks(
        player: String,
        vararg cases: Pair<RawTrack, String?>,
    ) {
        cases.forEach { (track, link) ->
            assertEquals(link, ListenLinks.linkFor(track = track, player = player), "$player $track")
        }
    }

    @Test
    fun `links Spotify tracks and episodes`() {
        val track = "https://open.spotify.com/track/$spotify"
        assertLinks(
            "com.spotify.music",
            bare.copy(mediaId = "spotify:track:$spotify") to track,
            bare.copy(mediaId = "spotify:episode:$spotify") to "https://open.spotify.com/episode/$spotify",
            bare.copy(mediaId = spotify, album = "Discovery") to track,
            bare.copy(mediaId = spotify) to null,
            bare.copy(mediaId = "short", album = "Discovery") to null,
            bare.copy(mediaId = "spotify:track:short") to null,
            bare.copy(mediaId = "spotify:episode:short") to null,
            bare to null,
        )
    }

    @Test
    fun `links SmartTube media IDs to YouTube`() {
        listOf(
            "com.liskovsoft.smarttubetv",
            "com.liskovsoft.smarttubetv.beta",
            "app.smarttube",
            "org.smarttube.beta",
            "org.smarttube.stable",
            "app.smarttube.fdroid",
        ).forEach { player ->
            assertLinks(player, bare.copy(mediaId = video) to youTube, bare.copy(mediaId = "42") to null)
        }
    }

    @Test
    fun `links LibreTube and Namida by their video ID`() {
        listOf("com.github.libretube", "com.msob7y.namida").forEach { player ->
            assertLinks(player, bare.copy(videoId = video) to youTube, bare.copy(mediaId = video) to null)
        }
    }

    @Test
    fun `links ViMusic by its queue item only`() {
        assertLinks(
            "it.vfsfitvnm.vimusic",
            bare.copy(queueMediaId = video, mediaId = "aaaaaaaaaaa") to youTube,
            bare.copy(mediaId = video) to null,
        )
    }

    @Test
    fun `links Metrolist's bare and encoded IDs`() {
        val encoded = Base64.getUrlEncoder().withoutPadding().encodeToString(video.encodeToByteArray())
        assertLinks(
            "com.metrolist.music",
            bare.copy(mediaId = video) to youTubeMusic,
            bare.copy(mediaId = "auto:queue:3:$encoded") to youTubeMusic,
            bare.copy(mediaId = "auto:queue:3:$encoded=") to youTubeMusic,
            bare.copy(mediaId = "auto:queue:3:!!!") to null,
            bare.copy(mediaId = "auto:queue:3:YWJj") to null,
            bare to null,
        )
    }

    @Test
    fun `links InnerTune, Harmony and OuterTune to YouTube Music`() {
        listOf("com.malopieds.innertune", "com.anandnet.harmonymusic", "com.dd3boh.outertune").forEach { player ->
            assertLinks(player, bare.copy(mediaId = video) to youTubeMusic, bare.copy(mediaId = "42") to null)
        }
    }

    @Test
    fun `links any app by a YouTube thumbnail`() {
        assertLinks(
            "some.app",
            bare.copy(artUri = "https://i.ytimg.com/vi/$video/hqdefault.jpg") to youTube,
            bare.copy(artUri = "http://i9.ytimg.com/vi/$video/default.jpg") to youTube,
            bare.copy(artUri = "https://i.ytimg.com/vi_webp/$video/maxresdefault.webp") to youTube,
            bare.copy(artUri = "https://example.com/vi/$video/hqdefault.jpg") to null,
        )
        assertLinks("com.spotify.music", bare.copy(artUri = "https://i.ytimg.com/vi/$video/0.jpg") to youTube)
    }

    @Test
    fun `makes no link of IDs no rule covers`() {
        assertLinks("org.schabi.newpipe", bare.copy(mediaId = "3") to null)
        assertLinks("com.cappielloantonio.tempo", bare.copy(mediaId = video) to null)
    }
}
