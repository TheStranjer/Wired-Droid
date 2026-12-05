package zone.thewired.droid.feature.autoscrobble

import zone.thewired.droid.core.data.listens.PendingListen
import zone.thewired.droid.core.datastore.AutoScrobbleSettings
import zone.thewired.droid.core.nowplaying.CompletedPlay
import zone.thewired.droid.core.nowplaying.RawTrack
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Instant

/** The pure decisions behind a listen. */
class ListenDecisionsTest {
    @Test
    fun `makes no listen of a play without a title`() {
        val play =
            CompletedPlay(
                player = "com.spotify.music",
                track = RawTrack(" "),
                playedMillis = 100_000,
                countedAt = Instant.fromEpochMilliseconds(0),
            )

        val listen = play.toListen(settings = AutoScrobbleSettings(), accounts = setOf("a"), label = "Spotify")

        assertNull(listen)
    }

    @Test
    fun `links a play to what its player exposed`() {
        val track = RawTrack(title = "One More Time", album = "Discovery", mediaId = "6rqhFgbbKwnb9MLmUQDhG6")

        assertEquals("https://open.spotify.com/track/6rqhFgbbKwnb9MLmUQDhG6", linkOf("com.spotify.music", track))
        assertEquals("", linkOf("some.app", track))
    }

    @Test
    fun `names the app only for the accounts that send its name`() {
        val settings = AutoScrobbleSettings(accountNamedPlayers = mapOf("a" to setOf("com.spotify.music")))

        val listen = assertNotNull(listenFor(settings))

        assertEquals(setOf("a"), listen.namedFor)
        assertEquals("Spotify", listen.draft.source)
    }

    @Test
    fun `leaves the app unnamed when no account sends its name`() {
        val listen = assertNotNull(listenFor(AutoScrobbleSettings()))

        assertEquals(emptySet(), listen.namedFor)
        assertEquals("", listen.draft.source)
    }

    /** The listen made for the accounts "a" and "b" by [settings] when Spotify played a song. */
    private fun listenFor(settings: AutoScrobbleSettings): PendingListen? {
        val play =
            CompletedPlay(
                player = "com.spotify.music",
                track = RawTrack("One More Time"),
                playedMillis = 100_000,
                countedAt = Instant.fromEpochMilliseconds(0),
            )
        return play.toListen(settings = settings, accounts = setOf("a", "b"), label = "Spotify")
    }

    /** The link of the listen made when [player] played [track]. */
    private fun linkOf(
        player: String,
        track: RawTrack,
    ): String? {
        val play =
            CompletedPlay(
                player = player,
                track = track,
                playedMillis = 100_000,
                countedAt = Instant.fromEpochMilliseconds(0),
            )
        val listen = play.toListen(settings = AutoScrobbleSettings(), accounts = setOf("a"), label = "Spotify")
        return listen?.run { draft.externalLink }
    }
}
