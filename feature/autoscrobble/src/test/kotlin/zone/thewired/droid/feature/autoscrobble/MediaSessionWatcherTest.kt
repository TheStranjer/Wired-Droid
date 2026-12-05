package zone.thewired.droid.feature.autoscrobble

import android.app.Application
import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import zone.thewired.droid.core.nowplaying.PlaySnapshot
import zone.thewired.droid.core.nowplaying.RawTrack
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What [MediaSessionWatcher] tells its sink as sessions come, change and go. */
@RunWith(AndroidJUnit4::class)
class MediaSessionWatcherTest {
    /** The context sessions are made with. */
    private val context: Application = ApplicationProvider.getApplicationContext()

    /** The system's session manager, faked by Robolectric. */
    private val manager: MediaSessionManager = context.getSystemService(MediaSessionManager::class.java)

    /** What the watcher reports. */
    private val sink = AutoScrobbleFixtures.RecordingSink()

    /** What the watcher logs. */
    private val log = AutoScrobbleFixtures.RecordingLog()

    /** The watcher under test, over the platform's sessions. */
    private val watcher =
        watcherOf(PlatformActiveSessions(manager, ComponentName(context, NowPlayingListener::class.java)))

    @Test
    fun `reports connected, then each session`() {
        add(controller(SPOTIFY))

        watcher.start()

        assertEquals(listOf("connected", "snapshot $SPOTIFY"), sink.events)
        assertEquals(listOf(snapshot(SPOTIFY, "Duvet")), sink.snapshots)
        assertEquals(
            listOf("Debug NowPlaying: sessions: 1 ($SPOTIFY)", "Info NowPlaying: keys $SPOTIFY: TITLE"),
            log.lines,
        )
    }

    @Test
    fun `reports a session that appears later`() {
        watcher.start()

        add(controller(SPOTIFY))

        assertEquals(listOf("connected", "snapshot $SPOTIFY"), sink.events)
    }

    @Test
    fun `reports metadata and state changes`() {
        val controller = controller(SPOTIFY)
        add(controller)
        watcher.start()

        val metadata = AutoScrobbleFixtures.metadata("Next")
        shadowOf(controller).setMetadata(metadata)
        sink.snapshots.clear()
        // The callbacks are called directly: the watcher hears of the change before the assertion.
        shadowOf(controller).callbacks.forEach { it.onMetadataChanged(metadata) }

        assertEquals(listOf(snapshot(SPOTIFY, "Next")), sink.snapshots)

        val paused = AutoScrobbleFixtures.playbackState(PlaybackState.STATE_PAUSED)
        shadowOf(controller).setPlaybackState(paused)
        sink.snapshots.clear()
        shadowOf(controller).callbacks.forEach { it.onPlaybackStateChanged(paused) }

        assertEquals(listOf(snapshot(SPOTIFY, "Next").copy(isPlaying = false)), sink.snapshots)
    }

    @Test
    fun `reports a destroyed session as gone`() {
        val controller = controller(SPOTIFY)
        add(controller)
        watcher.start()

        // A copy: the watcher unregisters its callback while it is being called.
        shadowOf(controller).callbacks.toList().forEach { it.onSessionDestroyed() }

        assertEquals("gone $SPOTIFY", sink.events.last())
        assertTrue(shadowOf(controller).callbacks.isEmpty())
    }

    @Test
    fun `prefers the local playing session of an app`() {
        add(controller("p", title = "Cast", isRemote = true))
        add(controller("p", title = "Paused", state = PlaybackState.STATE_PAUSED))
        add(controller("p", title = "Local"))

        watcher.start()

        assertEquals(listOf(snapshot("p", "Local")), sink.snapshots)
    }

    @Test
    fun `reports a session that went away`() {
        val sessions = AutoScrobbleFixtures.FakeSessions(active = listOf(controller(SPOTIFY)))
        watcherOf(sessions).start()

        checkNotNull(sessions.listener).invoke(emptyList())

        assertEquals(listOf("connected", "snapshot $SPOTIFY", "gone $SPOTIFY"), sink.events)
    }

    @Test
    fun `reports access lost`() {
        val sessions = AutoScrobbleFixtures.FakeSessions(failure = SecurityException("no access"))

        watcherOf(sessions).start()

        assertEquals(listOf("connected", "access lost"), sink.events)
        assertEquals(listOf("Warn NowPlaying: access missing: SecurityException"), log.lines)
    }

    @Test
    fun `stop unregisters and reports gone`() {
        val controllers = listOf(controller(SPOTIFY), controller(SPOTIFY), controller("other"))
        controllers.forEach(::add)
        watcher.start()
        sink.events.clear()

        watcher.stop()

        assertTrue(controllers.all { shadowOf(it).callbacks.isEmpty() })
        assertEquals(listOf("gone $SPOTIFY", "gone other"), sink.events)
    }

    @Test
    fun `stop stops listening for sessions`() {
        val sessions = AutoScrobbleFixtures.FakeSessions()
        val stopped = watcherOf(sessions)
        stopped.start()

        stopped.stop()

        assertNull(sessions.listener)
    }

    @Test
    fun `logs key names once per change and never the values`() {
        val controller = controller(SPOTIFY)
        add(controller)
        watcher.start()
        shadowOf(controller).callbacks.forEach { it.onMetadataChanged(AutoScrobbleFixtures.metadata("Duvet")) }
        val richer =
            MediaMetadata
                .Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, "Secret title")
                .putString(MediaMetadata.METADATA_KEY_ARTIST, "Secret artist")
                .build()

        shadowOf(controller).setMetadata(richer)
        repeat(2) {
            shadowOf(controller).callbacks.forEach { callback -> callback.onMetadataChanged(richer) }
        }

        assertEquals(
            listOf("Info NowPlaying: keys $SPOTIFY: TITLE", "Info NowPlaying: keys $SPOTIFY: ARTIST, TITLE"),
            keyLines(),
        )
        assertTrue(log.lines.none { "Secret" in it || "Duvet" in it })
    }

    @Test
    fun `logs key names again after a stop`() {
        add(controller(SPOTIFY))
        watcher.start()
        watcher.stop()

        watcher.start()

        assertEquals(List(2) { "Info NowPlaying: keys $SPOTIFY: TITLE" }, keyLines())
    }

    /** The lines of [log] that name metadata keys. */
    private fun keyLines(): List<String> = log.lines.filter { ": keys " in it }

    /** A watcher over [sessions] that reports to [sink] and [log]. */
    private fun watcherOf(sessions: ActiveSessions): MediaSessionWatcher = MediaSessionWatcher(sessions, sink, log)

    /** A controller as [AutoScrobbleFixtures.controller] makes it. */
    private fun controller(
        pkg: String,
        title: String = "Duvet",
        state: Int = PlaybackState.STATE_PLAYING,
        isRemote: Boolean = false,
    ): MediaController =
        AutoScrobbleFixtures.controller(
            context = context,
            pkg = pkg,
            title = title,
            state = state,
            isRemote = isRemote,
        )

    /** Makes [controller]'s session active, and lets the listeners hear of it. */
    private fun add(controller: MediaController) {
        shadowOf(manager).addController(controller)
        shadowOf(Looper.getMainLooper()).idle()
    }

    /** The snapshot of [pkg] playing [title] on this phone, as the fixtures set it up. */
    private fun snapshot(
        pkg: String,
        title: String,
    ): PlaySnapshot = PlaySnapshot(player = pkg, track = RawTrack(title), isPlaying = true, positionMillis = 1_000L)

    private companion object {
        /** A player's package name. */
        const val SPOTIFY = "com.spotify.music"
    }
}
