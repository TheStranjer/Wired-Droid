package zone.thewired.droid.feature.compose

import kotlinx.coroutines.flow.update

/** Starts a poll with two empty options; nothing happens when the post has media or a poll already. */
public fun ComposeViewModel.addPoll() {
    mutableState.update { it.withNewPoll() }
}

/** Drops the poll. */
public fun ComposeViewModel.removePoll() {
    mutableState.update { it.withoutPoll() }
}

/** Sets the text of the poll option at [index], cut to the length the server allows. */
public fun ComposeViewModel.setOption(
    index: Int,
    text: String,
) {
    mutableState.update { it.withOption(index, text) }
}

/** Adds an empty option, up to the number the server allows. */
public fun ComposeViewModel.addOption() {
    mutableState.update { it.withAnotherOption() }
}

/** Removes the poll option at [index]; a poll keeps at least two. */
public fun ComposeViewModel.removeOption(index: Int) {
    mutableState.update { it.withoutOption(index) }
}

/** Sets how long the poll stays open, moved into the range the server allows. */
public fun ComposeViewModel.setDuration(seconds: Int) {
    mutableState.update { it.withPollDuration(seconds) }
}

/** Flips whether a voter may pick more than one option. */
public fun ComposeViewModel.toggleMultiple() {
    mutableState.update { it.withMultipleChoiceToggled() }
}
