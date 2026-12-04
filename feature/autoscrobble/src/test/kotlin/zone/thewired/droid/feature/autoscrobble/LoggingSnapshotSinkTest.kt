package zone.thewired.droid.feature.autoscrobble

import zone.thewired.droid.core.nowplaying.PlaySnapshot
import zone.thewired.droid.core.nowplaying.RawTrack
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The breadcrumbs [LoggingSnapshotSink] leaves. */
class LoggingSnapshotSinkTest {
    /** What the sink logs. */
    private val log = AutoScrobbleFixtures.RecordingLog()

    /** The sink under test. */
    private val sink = LoggingSnapshotSink(log)

    @Test
    fun `writes a line for each call, without the title`() {
        val track = RawTrack("Duvet", "bôa")

        sink.onConnected()
        sink.onSnapshot(PlaySnapshot("com.spotify.music", track, isPlaying = true))
        sink.onSnapshot(PlaySnapshot(player = "p", track = null, isPlaying = false, isRemote = true))
        sink.onPlayerGone("p")
        sink.onAccessLost()

        val expected =
            listOf(
                "connected",
                "snapshot com.spotify.music: playing, remote=false, has track",
                "snapshot p: not playing, remote=true, no track",
                "gone p",
                "access lost",
            ).map { "Debug NowPlaying: $it" }
        assertEquals(expected, log.lines)
        assertTrue(log.lines.none { "Duvet" in it || "bôa" in it })
    }
}
