package zone.thewired.droid.core.nowplaying

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** Which player [SessionArbiter] lets count. */
class SessionArbiterTest {
    /** The arbiter under test, with the default order. */
    private val arbiter = SessionArbiter(PlayerPriority())

    /** A dedicated music app. */
    private val spotify = "com.spotify.music"

    /** A video app. */
    private val youTube = "com.google.android.youtube"

    @Test
    fun `is idle when nothing plays`() {
        assertEquals(Arbitration.Idle, decide(emptyList()))
    }

    @Test
    fun `lets the only player win, even when bypassed`() {
        val alone = listOf(playing(youTube))

        assertEquals(Arbitration.Winner(youTube), decide(alone))
        assertEquals(Arbitration.Winner(youTube), decide(alone, isBypassed = true))
    }

    @Test
    fun `prefers the better ranked player`() {
        val both = listOf(playing(youTube, startedAt = 1), playing(spotify, startedAt = 2))

        assertEquals(Arbitration.Winner(spotify), decide(both))
    }

    @Test
    fun `keeps the earlier started of two equals`() {
        val both = listOf(playing("com.aspiro.tidal", startedAt = 2), playing(spotify, startedAt = 1))

        assertEquals(Arbitration.Winner(spotify), decide(both))
    }

    @Test
    fun `breaks a full tie by name`() {
        val both = listOf(playing(spotify), playing("com.aspiro.tidal"))

        assertEquals(Arbitration.Winner("com.aspiro.tidal"), decide(both))
    }

    @Test
    fun `asks when bypassed, best ranked first`() {
        val both = listOf(playing(youTube), playing(spotify))

        assertEquals(Arbitration.Contested(listOf(spotify, youTube)), decide(both, isBypassed = true))
    }

    @Test
    fun `follows the reader's choice`() {
        val both = listOf(playing(spotify), playing(youTube))

        assertEquals(Arbitration.Winner(youTube), decide(both, isBypassed = true, chosen = youTube))
        assertEquals(Arbitration.Winner(youTube), decide(both, chosen = youTube))
    }

    @Test
    fun `ignores a choice that is not playing`() {
        val both = listOf(playing(youTube), playing(spotify))
        val gone = "org.schabi.newpipe"

        assertEquals(Arbitration.Winner(spotify), decide(both, chosen = gone))
        assertEquals(
            Arbitration.Contested(listOf(spotify, youTube)),
            decide(both, isBypassed = true, chosen = gone),
        )
    }

    /** What the arbiter says about [players]. */
    private fun decide(
        players: List<PlayingPlayer>,
        isBypassed: Boolean = false,
        chosen: String? = null,
    ): Arbitration = arbiter.decide(players, isBypassed, chosen)

    /** [packageName], playing since [startedAt] milliseconds. */
    private fun playing(
        packageName: String,
        startedAt: Long = 0,
    ): PlayingPlayer = PlayingPlayer(packageName, Instant.fromEpochMilliseconds(startedAt))
}
