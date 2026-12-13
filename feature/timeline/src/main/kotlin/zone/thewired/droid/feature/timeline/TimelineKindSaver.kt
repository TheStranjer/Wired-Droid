package zone.thewired.droid.feature.timeline

import androidx.compose.runtime.saveable.Saver
import zone.thewired.droid.core.protocol.session.TimelineKind

/** The saved name of home, local, federated and the discovery timelines. */
private val SAVED_NAMES: Map<TimelineKind, String> =
    mapOf(
        TimelineKind.Home to "home",
        TimelineKind.Local to "local",
        TimelineKind.Federated to "federated",
        TimelineKind.Connected to "connected",
        TimelineKind.Trending to "trending",
    )

/** What the saved form of a list starts with. */
private const val LIST_NAME = "list"

/** Parts the fields of a saved list; the title comes last, so it may hold anything. */
private const val SEPARATOR = '\n'

/** How many fields a saved list has: its name, id and title. */
private const val LIST_FIELDS = 3

/**
 * Saves which switchable timeline (home, local, federated, a discovery timeline or a list) is shown, so it
 * survives leaving the screen and the process being killed. Other kinds are not saved: they are fixed by the
 * screen's destination.
 */
internal val timelineKindSaver: Saver<TimelineKind, String> =
    Saver(
        save = { kind ->
            if (kind is TimelineKind.List) {
                "$LIST_NAME$SEPARATOR${kind.id}$SEPARATOR${kind.title}"
            } else {
                SAVED_NAMES[kind]
            }
        },
        restore = { saved -> restoreKind(saved) },
    )

/** The timeline [saved] stands for, or null when it stands for none. */
private fun restoreKind(saved: String): TimelineKind? {
    val fields = saved.split(SEPARATOR, limit = LIST_FIELDS)
    return if (fields.size == LIST_FIELDS && fields[0] == LIST_NAME) {
        TimelineKind.List(id = fields[1], title = fields[2])
    } else {
        SAVED_NAMES.entries.firstOrNull { it.value == saved }?.key
    }
}
