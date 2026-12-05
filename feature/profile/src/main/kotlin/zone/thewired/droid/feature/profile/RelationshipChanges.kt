package zone.thewired.droid.feature.profile

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.Relationship
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.ProfileApi
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.valueOrNull
import zone.thewired.droid.core.ui.post.PostNavigationEvent

/**
 * Changes how the signed-in account relates to the profile in [header] (follow, mute, block), one change at a
 * time, and keeps a result that arrives while the profile is not loaded. Failures go to [send].
 */
internal class RelationshipChanges(
    private val header: MutableStateFlow<ProfileHeaderState>,
    private val session: Deferred<AccountSession?>,
    private val scope: CoroutineScope,
    private val log: LogSink,
    private val send: (PostNavigationEvent) -> Unit,
) {
    /** A result that arrived while the header was not loaded, laid over the next loaded header. */
    private var pending: Relationship? = null

    /**
     * Changes the relationship with [change], given the current one; the profile is busy until the server
     * answers, and a failure keeps the old relationship. [step] names the change in the log.
     */
    fun request(
        step: String,
        change: suspend (ProfileApi, Relationship) -> Outcome<Relationship>,
    ) {
        val loaded = header.value as? ProfileHeaderState.Loaded ?: return
        val relationship = loaded.relationship ?: return
        if (loaded.isFollowBusy) return
        header.value = loaded.copy(isFollowBusy = true)
        log.debug("$step requested")
        scope.launch {
            val api = session.await()?.profiles
            val outcome = api?.let { change(it, relationship) } ?: Outcome.Failure(SessionError.Unauthorized)
            val updated = outcome.valueOrNull()
            header.update { it.finishedFollow(updated = updated) }
            if (updated != null && header.value !is ProfileHeaderState.Loaded) {
                pending = updated
                log.debug("follow result kept until the profile loads")
            }
            if (outcome is Outcome.Failure) {
                log.debug("$step failed: ${outcome.error}")
                send(PostNavigationEvent.ShowError(outcome.error))
            }
        }
    }

    /** [state] with a result that came in while it loaded, which is newer than what the server sent. */
    fun layOver(state: ProfileHeaderState): ProfileHeaderState {
        val kept = pending
        return if (state is ProfileHeaderState.Loaded && kept != null) {
            pending = null
            state.copy(relationship = kept, isFollowBusy = false)
        } else {
            state
        }
    }
}
