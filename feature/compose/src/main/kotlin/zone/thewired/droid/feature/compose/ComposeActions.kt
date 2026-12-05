package zone.thewired.droid.feature.compose

import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.Visibility

/** What the composer screen can ask for, bundled so the screen takes one parameter for them. */
internal data class ComposeActions(
    /** The fields the reader types into; they are edited directly, so no keystroke is lost. */
    val fields: ComposeFields,
    /** Shows or hides the content warning field. */
    val onToggleSpoiler: () -> Unit,
    /** Switches the text between Markdown and plain text. */
    val onToggleMarkdown: () -> Unit,
    /** Picks who may see the post. */
    val onSelectVisibility: (Visibility) -> Unit,
    /** Sets the post's language, or automatic for null. */
    val onSelectLanguage: (String?) -> Unit,
    /** Drops an account from the reply's recipients, or adds it back. */
    val onToggleRecipient: (Handle) -> Unit,
    /** Publishes the post. */
    val onSend: () -> Unit,
    /** Hides the failure of the last send. */
    val onDismissSendFailure: () -> Unit,
    /** Leaves the composer without sending. */
    val onClose: () -> Unit,
    /** Changes the media of the post. */
    val media: MediaActions,
    /** Changes the poll of the post. */
    val poll: PollActions,
    /** Changes when the post goes out. */
    val schedule: ScheduleActions,
    /** Recovers from a reply target that could not be loaded. */
    val reply: ReplyRecoveryActions,
    /** Opens the list of kept drafts, or null when there is nowhere to show it. */
    val onOpenDrafts: (() -> Unit)? = null,
)

/**
 * The actions of the screen of this view model; [onClose] leaves the composer, [onAddMedia] opens the picker
 * and [onOpenDrafts], when given, opens the list of kept drafts.
 */
internal fun ComposeViewModel.toActions(
    onClose: () -> Unit,
    onAddMedia: () -> Unit,
    onOpenDrafts: (() -> Unit)? = null,
): ComposeActions =
    ComposeActions(
        fields = ComposeFields(text = textField, spoiler = spoilerField),
        onToggleSpoiler = this::toggleSpoiler,
        onToggleMarkdown = this::toggleMarkdown,
        onSelectVisibility = this::selectVisibility,
        onSelectLanguage = this::selectLanguage,
        onToggleRecipient = this::toggleRecipient,
        onSend = this::send,
        onDismissSendFailure = this::dismissSendFailure,
        onClose = onClose,
        media =
            MediaActions(
                onAdd = onAddMedia,
                onDescriptionChange = this::setDescription,
                onRemove = this::removeMedia,
                onRetry = this::retryUpload,
                onToggleSensitive = this::toggleSensitive,
                onDismissExpired = this::dismissExpiredMedia,
            ),
        poll =
            PollActions(
                onAdd = this::addPoll,
                onRemove = this::removePoll,
                onOptionChange = this::setOption,
                onAddOption = this::addOption,
                onRemoveOption = this::removeOption,
                onDurationChange = this::setDuration,
                onToggleMultiple = this::toggleMultiple,
            ),
        schedule = ScheduleActions(onPick = this::schedule, onClear = this::clearSchedule),
        reply =
            ReplyRecoveryActions(
                onRetry = this::retryReply,
                onContinue = this::continueUnchecked,
                onKeepFollowersOnly = this::keepFollowersOnly,
                onMakePublic = this::makeReplyPublic,
                onDiscard = this::discardDraft,
            ),
        onOpenDrafts = onOpenDrafts,
    )
