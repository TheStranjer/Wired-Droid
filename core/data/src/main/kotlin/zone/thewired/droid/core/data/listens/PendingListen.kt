package zone.thewired.droid.core.data.listens

import zone.thewired.droid.core.protocol.session.ScrobbleDraft
import kotlin.time.Instant

/** A listen waiting to be confirmed or posted. */
public data class PendingListen(
    /** Identifies it in the queue; made from when it counted and its player. */
    val id: String,
    /** The package name of the app that played it. */
    val player: String,
    /** What will be posted. */
    val draft: ScrobbleDraft,
    /** The `storageKey`s of the accounts it has still to be posted to. */
    val accounts: Set<String>,
    /** Whether it may be posted: the reader confirmed it, or it needed no check. */
    val isConfirmed: Boolean,
    /** When it entered the queue. */
    val queuedAt: Instant,
    /** The `storageKey`s of the accounts that send the app's name ([ScrobbleDraft.source]) with it. */
    val namedFor: Set<String> = emptySet(),
)
