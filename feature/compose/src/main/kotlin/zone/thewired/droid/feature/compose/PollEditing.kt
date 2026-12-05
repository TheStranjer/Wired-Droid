package zone.thewired.droid.feature.compose

/**
 * This state with a new poll, unless the server takes none or it has a poll or media already: a post holds
 * either, never both.
 */
internal fun ComposeUiState.withNewPoll(): ComposeUiState =
    if (!isPollAllowed) {
        this
    } else {
        copy(poll = PollEditorState(durationSeconds = limits.clampPollDuration(POLL_DEFAULT_DURATION_SECONDS)))
    }

/** This state without its poll. */
internal fun ComposeUiState.withoutPoll(): ComposeUiState = copy(poll = null)

/** This state with the option at [index] set to [text], cut to what the server allows; a missing option is ignored. */
internal fun ComposeUiState.withOption(
    index: Int,
    text: String,
): ComposeUiState =
    editPoll { poll ->
        val cut = text.truncated(limits.maxPollOptionCharacters)
        if (index !in poll.options.indices) {
            poll
        } else {
            poll.copy(options = poll.options.mapIndexed { at, option -> if (at == index) cut else option })
        }
    }

/** This state with one more empty option, unless the poll has as many as the server allows. */
internal fun ComposeUiState.withAnotherOption(): ComposeUiState =
    editPoll { poll ->
        if (poll.options.size >= limits.maxPollOptions) poll else poll.copy(options = poll.options + "")
    }

/** This state without the option at [index]; a poll keeps at least [POLL_MIN_OPTIONS] options. */
internal fun ComposeUiState.withoutOption(index: Int): ComposeUiState =
    editPoll { poll ->
        if (index !in poll.options.indices || poll.options.size <= POLL_MIN_OPTIONS) {
            poll
        } else {
            poll.copy(options = poll.options.filterIndexed { at, _ -> at != index })
        }
    }

/** This state with the poll open for [seconds], moved into the range the server allows. */
internal fun ComposeUiState.withPollDuration(seconds: Int): ComposeUiState =
    editPoll { it.copy(durationSeconds = limits.clampPollDuration(seconds)) }

/** This state with the poll's multiple-choice switch flipped. */
internal fun ComposeUiState.withMultipleChoiceToggled(): ComposeUiState =
    editPoll { it.copy(isMultipleChoice = !it.isMultipleChoice) }

/** Applies [change] to the poll; without a poll this state stays as it is. */
private fun ComposeUiState.editPoll(change: (PollEditorState) -> PollEditorState): ComposeUiState =
    poll?.let { copy(poll = change(it)) } ?: this
