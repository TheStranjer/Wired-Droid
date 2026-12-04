package zone.thewired.droid.feature.thread

import zone.thewired.droid.core.protocol.session.PostThread
import zone.thewired.droid.core.protocol.session.SessionError

/** What the thread screen shows. */
public sealed interface ThreadUiState {
    /** The thread is being fetched. */
    public data object Loading : ThreadUiState

    /** The thread arrived, with the local changes to its posts already applied. */
    public data class Loaded(
        /** The conversation around the post that was opened. */
        val thread: PostThread,
        /** Whether a newer copy of the thread is being fetched while this one stays on screen. */
        val isRefreshing: Boolean = false,
        /** Why the last refresh failed, or null when it did not; the thread shown is the older copy. */
        val refreshError: SessionError? = null,
    ) : ThreadUiState

    /** The thread could not be fetched. */
    public data class Failed(
        /** Why it failed. */
        val error: SessionError,
    ) : ThreadUiState
}
