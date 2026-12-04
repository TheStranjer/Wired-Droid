package zone.thewired.droid.core.data.listens

import kotlinx.coroutines.flow.Flow
import zone.thewired.droid.core.protocol.session.ScrobbleDraft

/** The listens waiting to be confirmed or posted, kept on disk. */
public interface ListenQueue {
    /** Every waiting listen, oldest first. */
    public val listens: Flow<List<PendingListen>>

    /** Adds [listen]; when more than [MAX_LISTENS] wait, the oldest are dropped. */
    public suspend fun add(listen: PendingListen)

    /** Marks the listen [id] confirmed, with [draft] as the reader edited it; nothing when it is gone. */
    public suspend fun confirm(
        id: String,
        draft: ScrobbleDraft,
    )

    /** Removes the listen [id]: the reader skipped it. */
    public suspend fun discard(id: String)

    /** Records that the listen [id] is done with [account]; the listen goes once no account is left. */
    public suspend fun markDone(
        id: String,
        account: String,
    )

    /** Constants. */
    public companion object {
        /** The most listens the queue keeps. */
        public const val MAX_LISTENS: Int = 200
    }
}
