package zone.thewired.droid.feature.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.ErrorBanner
import zone.thewired.droid.core.designsystem.component.GlyphButton
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.ui.post.PostCard
import zone.thewired.droid.core.ui.post.QuotedPostPreview
import zone.thewired.droid.core.ui.post.label
import java.time.ZoneId
import kotlin.time.Instant

/** The space around the composer's content. */
private val SCREEN_PADDING = 12.dp

/** The fewest lines the text field shows, so there is room to write. */
private const val MIN_LINES = 6

/**
 * The composer: a heading that shows the writing account, with a close button, a preview of the post being
 * replied to, the optional content warning and the text of the post, the post being quoted, its media and
 * poll, and a bottom bar. The text field is focused when the screen opens. A reply target that could not be
 * loaded shows a banner above the draft, and going on without it opens a dialog that asks who may see the
 * reply. A failed send shows a banner with a retry above the bottom bar. Other failures show through
 * [snackbar]; [now] is a parameter so the caller decides when ages tick. A scheduled post shows its time in
 * [zone] above the bottom bar.
 */
@Composable
internal fun ComposeScreen(
    state: ComposeUiState,
    now: Instant,
    actions: ComposeActions,
    snackbar: SnackbarHostState,
    modifier: Modifier = Modifier,
    zone: ZoneId = ZoneId.systemDefault(),
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        focus.requestFocus()
    }
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(WiredTheme.colors.background)
                .safeDrawingPadding()
                .imePadding(),
    ) {
        ComposeTopRow(
            title = state.heading(),
            account = state.accountHandle,
            onClose = actions.onClose,
            onOpenDrafts = actions.onOpenDrafts,
        )
        ComposeBody(
            state = state,
            now = now,
            actions = actions,
            focus = focus,
            modifier = Modifier.weight(1f),
        )
        state.sendFailure?.let { error ->
            ErrorBanner(
                message = stringResource(R.string.compose_send_failed, error.label()),
                modifier = Modifier.padding(horizontal = SCREEN_PADDING),
                onRetry = actions.onSend,
                onDismiss = actions.onDismissSendFailure,
            )
        }
        SnackbarHost(hostState = snackbar)
        EmojiSuggestions(text = actions.fields.text, modifier = Modifier.padding(horizontal = SCREEN_PADDING))
        state.scheduledAt?.let { at ->
            val padding = Modifier.padding(horizontal = SCREEN_PADDING)
            ScheduleLine(at = at, zone = zone, onClear = actions.schedule.onClear, modifier = padding)
        }
        ComposeBottomBar(state = state, actions = actions, now = now, zone = zone)
    }
    if (state.isReplyVisibilityAsked) ReplyVisibilityDialog(actions = actions.reply)
}

/** Whether a post the draft builds on is still loading: the one answered, quoted or edited. */
private val ComposeUiState.isLoadingPost: Boolean
    get() = isLoadingReply || isLoadingQuote || isLoadingEdit

/**
 * The scrolling part of the composer: what concerns the post being answered, the fields, the quoted post,
 * the media and the poll. [focus] is given to the text field.
 */
@Composable
private fun ComposeBody(
    state: ComposeUiState,
    now: Instant,
    actions: ComposeActions,
    focus: FocusRequester,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(horizontal = SCREEN_PADDING),
        verticalArrangement = Arrangement.spacedBy(SCREEN_PADDING),
    ) {
        state.replyFailure?.let { ReplyFailureBanner(error = it, actions = actions.reply) }
        if (state.isReplyUnchecked) ReplyUncheckedNote()
        if (state.isLoadingPost) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        state.replyTo?.let { target ->
            PostCard(post = target, now = now, onAction = {}, areActionsShown = false)
        }
        if (state.replyRecipients.isNotEmpty()) {
            ReplyRecipients(state = state, onToggle = actions.onToggleRecipient)
        }
        if (state.isSpoilerShown) {
            SpoilerField(state = actions.fields.spoiler)
        }
        OutlinedTextField(
            state = actions.fields.text,
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
            label = { Text(stringResource(R.string.compose_text_hint)) },
            textStyle = MaterialTheme.typography.bodyLarge,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = MIN_LINES),
        )
        state.quoteOf?.let { quoted -> QuotedPostPreview(post = quoted, now = now) }
        ExpiredMediaNote(count = state.expiredMediaCount, onDismiss = actions.media.onDismissExpired)
        AttachmentList(state = state, actions = actions.media)
        state.poll?.let { poll -> PollEditor(poll = poll, limits = state.limits, actions = actions.poll) }
    }
}

/**
 * The heading [title] with the writing [account] when it is known, the button that closes the composer, and
 * `[drafts]` below them when [onOpenDrafts] is given: on one line with both, a long handle would leave the
 * title no room on a narrow phone.
 */
@Composable
private fun ComposeTopRow(
    title: String,
    account: String?,
    onClose: () -> Unit,
    onOpenDrafts: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = SCREEN_PADDING)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ScreenHeader(title = title, modifier = Modifier.weight(1f), account = account)
            GlyphButton(glyph = Glyph.Close, label = stringResource(R.string.compose_close), onClick = onClose)
        }
        onOpenDrafts?.let { openDrafts ->
            BracketButton(
                label = stringResource(R.string.compose_drafts),
                onClick = openDrafts,
                modifier = Modifier.align(Alignment.End),
            )
        }
    }
}

/** The one-line field for the content warning, which edits [state]. */
@Composable
private fun SpoilerField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        state = state,
        modifier = modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.compose_spoiler_hint)) },
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
    )
}

/** The heading that says whether this draft is an edit, a quote, a reply or a new post. */
@Composable
@ReadOnlyComposable
private fun ComposeUiState.heading(): String =
    stringResource(
        when {
            isEdit -> R.string.compose_edit_header
            quoteOf != null || isLoadingQuote -> R.string.compose_quote_header
            isReply || replyTo != null || isLoadingReply -> R.string.compose_reply_header
            else -> R.string.compose_header
        },
    )
