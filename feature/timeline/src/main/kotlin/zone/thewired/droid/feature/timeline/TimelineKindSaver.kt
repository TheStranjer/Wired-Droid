package zone.thewired.droid.feature.timeline

import androidx.compose.runtime.saveable.Saver
import zone.thewired.droid.core.protocol.session.TimelineKind

/** The saved name of each timeline the reader can switch between. */
private val SAVED_NAMES: Map<TimelineKind, String> =
    mapOf(TimelineKind.Home to "home", TimelineKind.Local to "local", TimelineKind.Federated to "federated")

/**
 * Saves which of home, local and federated is shown, so it survives the process being killed. Other
 * kinds are not saved: they are fixed by the screen's destination.
 */
internal val timelineKindSaver: Saver<TimelineKind, String> =
    Saver(
        save = { kind -> SAVED_NAMES[kind] },
        restore = { name -> SAVED_NAMES.entries.firstOrNull { it.value == name }?.key },
    )
