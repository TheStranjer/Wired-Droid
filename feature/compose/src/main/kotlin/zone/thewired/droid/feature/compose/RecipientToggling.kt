package zone.thewired.droid.feature.compose

import zone.thewired.droid.core.model.Handle

/**
 * This state with [handle] dropped from [ComposeUiState.addressed] when it is there, or added back when it
 * is not; the order stays that of [ComposeUiState.replyRecipients], and a handle that is not among them
 * changes nothing.
 */
internal fun ComposeUiState.togglingRecipient(handle: Handle): ComposeUiState =
    copy(addressed = replyRecipients.filter { if (it == handle) it !in addressed else it in addressed })
