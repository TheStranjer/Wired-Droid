package zone.thewired.droid.feature.dms

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.ChatMessage
import zone.thewired.droid.core.ui.post.RefreshBannerReveal
import zone.thewired.droid.core.ui.post.pagedListFooter
import zone.thewired.droid.core.ui.post.pagedListRefreshBanner
import kotlin.time.Instant

/** The space around the input row. */
private val INPUT_PADDING = 8.dp

/** The space beside the header. */
private val HEADER_PADDING = 12.dp

/**
 * One chat: the other account's handle when it is known, the messages with the newest at the bottom,
 * and below them a field and a button to write the next one. Failures are shown through [snackbar].
 * A failed refresh is told by a banner just above the input row, next to the newest message.
 * [now] is a parameter so the caller decides when ages tick.
 */
@Composable
internal fun ChatScreen(
    messages: LazyPagingItems<ChatMessage>,
    state: ChatUiState,
    now: Instant,
    actions: ChatActions,
    snackbar: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().background(WiredTheme.colors.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            state.handle?.let { handle ->
                val openLabel = stringResource(R.string.dms_open_profile)
                PromptHeader(
                    title = handle,
                    modifier =
                        Modifier
                            .clickable(onClickLabel = openLabel, onClick = actions.onOpenParticipant)
                            .minimumInteractiveComponentSize()
                            .padding(horizontal = HEADER_PADDING),
                )
            }
            val listState = rememberLazyListState()
            RefreshBannerReveal(items = messages, listState = listState)
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), state = listState, reverseLayout = true) {
                pagedListRefreshBanner(messages)
                items(count = messages.itemCount, key = messages.itemKey { it.id }) { index ->
                    messages[index]?.let { message ->
                        MessageBubble(
                            message = message,
                            isOwn = message.authorId == state.ownId,
                            now = now,
                            actions = actions,
                        )
                    }
                }
                pagedListFooter(messages)
            }
            InputRow(state = state, actions = actions)
        }
        SnackbarHost(hostState = snackbar, modifier = Modifier.align(Alignment.BottomStart))
    }
}

/** The field the next message is typed in and the button that sends it, which waits while one is on its way. */
@Composable
private fun InputRow(
    state: ChatUiState,
    actions: ChatActions,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().imePadding().padding(INPUT_PADDING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            state = actions.draft,
            modifier = Modifier.weight(1f),
            placeholder = { Text(text = stringResource(R.string.dms_message_hint)) },
            colors =
                OutlinedTextFieldDefaults.colors(
                    focusedTextColor = WiredTheme.colors.foreground,
                    unfocusedTextColor = WiredTheme.colors.foreground,
                    focusedBorderColor = WiredTheme.colors.borderFocus,
                    unfocusedBorderColor = WiredTheme.colors.borderIdle,
                    focusedPlaceholderColor = WiredTheme.colors.dim,
                    unfocusedPlaceholderColor = WiredTheme.colors.dim,
                    cursorColor = WiredTheme.colors.accent,
                ),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        BracketButton(
            label = stringResource(R.string.dms_send),
            onClick = actions.onSend,
            enabled = !state.isSending && actions.draft.text.isNotBlank(),
        )
    }
}
