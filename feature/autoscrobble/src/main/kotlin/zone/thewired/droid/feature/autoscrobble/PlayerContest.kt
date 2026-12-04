package zone.thewired.droid.feature.autoscrobble

import kotlinx.coroutines.flow.StateFlow

/** The players competing to count, when the reader picks by hand. */
public interface PlayerContest {
    /** The players waiting for the reader to pick one, best ranked first; empty when none are. */
    public val contested: StateFlow<List<String>>

    /** The reader picked [player]. */
    public fun choose(player: String)
}
