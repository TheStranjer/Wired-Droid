package zone.thewired.droid.feature.autoscrobble

import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink

/** What the platform's metadata keys begin with, left out of the log. */
private const val METADATA_KEY_PREFIX = "android.media.metadata."

/**
 * Follows every session in [sessions] and reports, for each app, what it plays to [sink]. Runs on the main
 * thread; writes breadcrumbs to [log].
 */
internal class MediaSessionWatcher(
    /** Where the sessions come from. */
    private val sessions: ActiveSessions,
    /** What hears what each app plays. */
    private val sink: PlaySnapshotSink,
    /** Where the breadcrumbs go. */
    private val log: LogSink,
) {
    /** The sessions followed now, by token. */
    private val watched = mutableMapOf<MediaSession.Token, Watched>()

    /** The metadata key names last logged for each app. */
    private val keysSeen = mutableMapOf<String, List<String>>()

    /** Starts following; reports access lost when it is missing. */
    fun start() {
        sink.onConnected()
        try {
            sessions.listen(::update)
            update(sessions.current())
        } catch (e: SecurityException) {
            note(message = "access missing: ${e::class.simpleName.orEmpty()}", level = LogLevel.Warn)
            sink.onAccessLost()
        }
    }

    /** Stops following and reports every followed app gone. */
    fun stop() {
        sessions.stopListening()
        val players = watched.values.map { it.controller.packageName }.distinct()
        watched.values.forEach { it.controller.unregisterCallback(it.callback) }
        watched.clear()
        keysSeen.clear()
        players.forEach(sink::onPlayerGone)
    }

    /** Takes [controllers] as the full list of sessions: follows the new ones and forgets the missing ones. */
    private fun update(controllers: List<MediaController>) {
        note("sessions: ${controllers.size} (${controllers.joinToString { it.packageName }})")
        controllers.filterNot { it.sessionToken in watched }.forEach(::watch)
        val present = controllers.map { it.sessionToken }.toSet()
        watched.keys.filterNot { it in present }.forEach(::forget)
        val players = controllers.map { it.packageName }.distinct()
        players.forEach(::report)
    }

    /** Follows the changes of [controller]'s session. */
    private fun watch(controller: MediaController) {
        val token = controller.sessionToken
        val callback =
            object : MediaController.Callback() {
                override fun onMetadataChanged(metadata: MediaMetadata?) {
                    noteKeys(controller)
                    report(controller.packageName)
                }

                override fun onPlaybackStateChanged(state: PlaybackState?) {
                    report(controller.packageName)
                }

                override fun onSessionDestroyed() {
                    // Forgetting a session also reports its app.
                    forget(token)
                }
            }
        controller.registerCallback(callback)
        watched[token] = Watched(controller = controller, callback = callback)
        noteKeys(controller)
    }

    /**
     * Logs the names, never the values, of the metadata keys of [controller] when they differ from the last ones
     * of its app. Internal, not private, because the session callback calls it.
     */
    internal fun noteKeys(controller: MediaController) {
        val player = controller.packageName
        val keys =
            controller.metadata
                ?.keySet()
                .orEmpty()
                .asSequence()
                .map { it.removePrefix(METADATA_KEY_PREFIX) }
                .sorted()
                .toList()
        if (keys == keysSeen[player]) return
        keysSeen[player] = keys
        note(message = "keys $player: ${keys.joinToString()}", level = LogLevel.Info)
    }

    /**
     * Stops following the session [token] and reports what its app plays without it. Internal, not private,
     * because the session callback calls it.
     */
    internal fun forget(token: MediaSession.Token) {
        val gone = watched.remove(token) ?: return
        gone.controller.unregisterCallback(gone.callback)
        report(gone.controller.packageName)
    }

    /**
     * Reports one snapshot for [player]: its session playing on this phone if any, else its first. Internal,
     * not private, because the session callback calls it.
     */
    internal fun report(player: String) {
        val snapshots =
            watched.values
                .asSequence()
                .map { it.controller }
                .filter { it.packageName == player }
                .map { it.toSnapshot() }
                .toList()
        val best = snapshots.firstOrNull { it.isPlaying && !it.isRemote } ?: snapshots.firstOrNull()
        if (best == null) sink.onPlayerGone(player) else sink.onSnapshot(best)
    }

    /** Writes [message] as a breadcrumb of [level]. */
    private fun note(
        message: String,
        level: LogLevel = LogLevel.Debug,
    ) {
        log.log(level = level, tag = NOW_PLAYING_TAG, message = message)
    }

    /** One followed session. */
    private data class Watched(
        /** The session's controller. */
        val controller: MediaController,
        /** The callback registered on [controller]. */
        val callback: MediaController.Callback,
    )
}
