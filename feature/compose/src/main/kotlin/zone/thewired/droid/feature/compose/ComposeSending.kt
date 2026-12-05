package zone.thewired.droid.feature.compose

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import zone.thewired.droid.core.protocol.session.SessionError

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

/** Shows the content warning field, or hides it and leaves the warning out of the post. */
public fun ComposeViewModel.toggleSpoiler() {
    mutableState.update { it.copy(isSpoilerShown = !it.isSpoilerShown) }
}

/** Hides the failure of the last send. */
public fun ComposeViewModel.dismissSendFailure() {
    mutableState.update { it.copy(sendFailure = null) }
}
