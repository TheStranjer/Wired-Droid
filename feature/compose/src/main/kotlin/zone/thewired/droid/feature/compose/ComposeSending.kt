package zone.thewired.droid.feature.compose

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.map

/**
 * Waits for the files and, when [isDescribing], sends their changed descriptions, again while there is more to
 * do, since the reader may add a file or type while a description is on its way. An edit is not describing: its
 * descriptions travel with it. Returns the first blocker (a failed file, then a failed description), or null
 * when the draft is ready to publish.
 */
internal suspend fun ComposeViewModel.readyToPublish(isDescribing: Boolean): SessionError? {
    var blocker: SessionError?
    do {
        val settled = mutableState.first { !it.isAwaitingMedia }
        val failed = settled.attachments.firstNotNullOfOrNull { it.status as? AttachmentStatus.Failed }
        blocker =
            if (failed != null) {
                debug("send stopped: a file failed")
                failed.error
            } else if (isDescribing) {
                uploads.sendDescriptions()?.also { debug("send stopped: a description failed") }
            } else {
                null
            }
    } while (blocker == null && isDescribing && mutableState.value.isMediaUnfinished)
    return blocker
}

/**
 * Publishes the ready draft, as a reply to [replyToId] when there is one, or schedules it when it has a time.
 * A success deletes the kept draft and closes the composer; a failure keeps it and offers a retry.
 */
internal suspend fun ComposeViewModel.deliver(replyToId: String?) {
    val outcome = submit(draft = mutableState.value, replyToId = replyToId)
    debug("send finished: ${outcome::class.simpleName.orEmpty()}")
    when (outcome) {
        is Outcome.Success -> {
            finishDraft()
            mutableState.update { it.copy(isSending = false) }
            queue(outcome.value)
        }

        is Outcome.Failure -> {
            failSend(outcome.error)
        }
    }
}

/**
 * Hands [draft] to the server, to publish now or at its time; on success, the event to queue. Without a
 * session the account counts as signed out.
 */
private suspend fun ComposeViewModel.submit(
    draft: ComposeUiState,
    replyToId: String?,
): Outcome<ComposeEvent> {
    val session = sessionLookup.await() ?: return Outcome.Failure(SessionError.Unauthorized)
    val post = draft.toPostDraft(replyToId = replyToId, idempotencyKey = idempotencyKey)
    val at = draft.scheduledAt
    return if (at == null) {
        session.publishing.publish(post).map { ComposeEvent.Sent(it) }
    } else {
        session.publishing.schedule(post, at).map { ComposeEvent.Scheduled(it.at) }
    }
}

/** Shows the content warning field, or hides it and leaves the warning out of the post. */
public fun ComposeViewModel.toggleSpoiler() {
    mutableState.update { it.copy(isSpoilerShown = !it.isSpoilerShown) }
}

/** Hides the failure of the last send. */
public fun ComposeViewModel.dismissSendFailure() {
    mutableState.update { it.copy(sendFailure = null) }
}
