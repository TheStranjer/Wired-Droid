package zone.thewired.droid.feature.compose

import kotlinx.coroutines.flow.update
import zone.thewired.droid.core.model.Visibility

/** Goes on without the post being answered: still a reply, followers only, and the dialog asks who may see it. */
public fun ComposeViewModel.continueUnchecked() {
    mutableState.update { it.continuingUnchecked() }
    debug("reply continues unchecked: followers only")
}

/** Closes the dialog and keeps the unchecked reply followers only. */
public fun ComposeViewModel.keepFollowersOnly() {
    mutableState.update { it.copy(isReplyVisibilityAsked = false) }
    debug("reply visibility kept: followers only")
}

/** Closes the dialog and makes the unchecked reply public; the warning line stays. */
public fun ComposeViewModel.makeReplyPublic() {
    mutableState.update { it.copy(isReplyVisibilityAsked = false, visibility = Visibility.Public) }
    debug("reply visibility made public")
}

/** Throws the draft away; the screen closes without sending. */
public fun ComposeViewModel.discardDraft() {
    debug("draft discarded")
    queue(ComposeEvent.Discarded)
}

/** This state going on unchecked after a failed reply target; without a failure it stays as it is. */
internal fun ComposeUiState.continuingUnchecked(): ComposeUiState =
    if (replyFailure == null) {
        this
    } else {
        copy(
            replyFailure = null,
            isReplyUnchecked = true,
            isReplyVisibilityAsked = true,
            visibility = Visibility.FollowersOnly,
        )
    }
