package zone.thewired.droid.feature.compose

import kotlinx.coroutines.flow.update

/** Shows the content warning field, or hides it and leaves the warning out of the post. */
public fun ComposeViewModel.toggleSpoiler() {
    mutableState.update { it.copy(isSpoilerShown = !it.isSpoilerShown) }
}

/** Hides the failure of the last send. */
public fun ComposeViewModel.dismissSendFailure() {
    mutableState.update { it.copy(sendFailure = null) }
}
