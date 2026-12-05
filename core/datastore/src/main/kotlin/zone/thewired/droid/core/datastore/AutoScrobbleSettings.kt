package zone.thewired.droid.core.datastore

import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.nowplaying.PlayerMode

/** How auto-scrobble behaves; the defaults are what a reader who never opened its settings gets. */
public data class AutoScrobbleSettings(
    /** Whether the reader opted in. */
    val optIn: AutoScrobbleOptIn = AutoScrobbleOptIn.Undecided,
    /** The mode the reader chose per app package; apps not here use their catalogue default. */
    val playerModes: Map<String, PlayerMode> = emptyMap(),
    /** Per account `storageKey`, the packages whose listens it takes; an account not here takes none. */
    val accountPlayers: Map<String, Set<String>> = emptyMap(),
    /** Per account `storageKey`, the packages whose app name goes with its listens; none unless ticked. */
    val accountNamedPlayers: Map<String, Set<String>> = emptyMap(),
    /** The packages of every app seen playing, so the settings can list them. */
    val seenPlayers: Set<String> = emptySet(),
    /** Whether the reader picks the player each time two play at once, rather than the priority order. */
    val isPriorityBypassed: Boolean = false,
    /** Packages the reader put first in the priority order, best first; empty for the default order. */
    val priorityOrder: List<String> = emptyList(),
    /** Who may see auto-scrobbled listens. */
    val visibility: Visibility = Visibility.Public,
    /** Whether a foreground service keeps auto-scrobble alive, with a lasting notification. */
    val isKeptListening: Boolean = false,
)
