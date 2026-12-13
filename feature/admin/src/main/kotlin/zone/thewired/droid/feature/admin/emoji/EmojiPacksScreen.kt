package zone.thewired.droid.feature.admin.emoji

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.ErrorBanner
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminEmojiPack
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.ui.post.label
import zone.thewired.droid.core.ui.post.pagedListFooter
import zone.thewired.droid.feature.admin.R

/** The space beside the buttons and around the empty message. */
private val SCREEN_PADDING = 12.dp

/** The space beside the reload notice. */
private val NOTICE_SIDE_PADDING = 16.dp

/** The smallest the reload notice is, so it is always big enough to tap. */
private val MIN_NOTICE_HEIGHT = 48.dp

/** The key of the row that says there are no packs. */
private const val EMPTY_KEY = "wired:admin-emoji-packs:empty"

/**
 * The emoji packs list: a header with a back button and [account]; buttons to make a pack, reload the server's
 * emoji and (when [EmojiPacksActions.onOpenRemote] is set) get packs elsewhere; then [packs], an empty state or the
 * paging footer.
 */
@Composable
public fun EmojiPacksScreen(
    account: String?,
    state: EmojiPacksUiState,
    newPackName: TextFieldState,
    packs: LazyPagingItems<AdminEmojiPack>,
    actions: EmojiPacksActions,
    modifier: Modifier = Modifier,
) {
    var isCreating by rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxSize().background(WiredTheme.colors.background).safeDrawingPadding()) {
        ScreenHeader(
            title = stringResource(R.string.admin_section_emoji_packs),
            onBack = actions.onBack,
            account = account,
        )
        PackButtons(isBusy = state.isBusy, onNewPack = { isCreating = true }, actions = actions)
        state.error?.let { ErrorBanner(message = it.reason(), onDismiss = actions.onDismissError) }
        if (state.isReloaded) {
            ReloadedNotice(onDismiss = actions.onDismissNotice)
        }
        LazyColumn(modifier = Modifier.weight(1f)) {
            packRows(packs = packs, onOpen = actions.onOpenPack)
            packsFooter(packs)
        }
        if (isCreating) {
            NewPackDialog(
                name = newPackName,
                isBusy = state.isBusy,
                onCreate = {
                    actions.onCreatePack()
                    isCreating = false
                },
                onDismiss = { isCreating = false },
            )
        }
    }
}

/** The buttons above the list; the ones that change the server wait while [isBusy]. They wrap when text is large. */
@Composable
private fun PackButtons(
    isBusy: Boolean,
    onNewPack: () -> Unit,
    actions: EmojiPacksActions,
    modifier: Modifier = Modifier,
) {
    FlowRow(modifier = modifier.fillMaxWidth().padding(horizontal = SCREEN_PADDING)) {
        BracketButton(
            label = stringResource(R.string.admin_emoji_new_pack),
            onClick = onNewPack,
            enabled = !isBusy,
        )
        BracketButton(
            label = stringResource(R.string.admin_emoji_reload),
            onClick = actions.onReload,
            enabled = !isBusy,
        )
        actions.onOpenRemote?.let {
            BracketButton(label = stringResource(R.string.admin_emoji_get_packs), onClick = it)
        }
    }
}

/** What to say about this error: the server's own words when it gave some, else the error's short name. */
@Composable
private fun SessionError.reason(): String {
    val words = (this as? SessionError.Server)?.message.orEmpty()
    return words.ifBlank { label() }
}

/** Says the server read its emoji again; tapping it calls [onDismiss]. */
@Composable
private fun ReloadedNotice(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val text = stringResource(R.string.admin_emoji_reloaded)
    Text(
        text = text,
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = MIN_NOTICE_HEIGHT)
                .clickable(onClickLabel = text, onClick = onDismiss)
                .padding(horizontal = NOTICE_SIDE_PADDING),
        color = WiredTheme.colors.dim,
        style = MaterialTheme.typography.bodyMedium,
    )
}

/** The packs, each opening through [onOpen]. */
private fun LazyListScope.packRows(
    packs: LazyPagingItems<AdminEmojiPack>,
    onOpen: (String) -> Unit,
) {
    items(count = packs.itemCount, key = packs.itemKey { it.name }) { index ->
        packs[index]?.let { pack ->
            PackRow(pack = pack, onOpen = { onOpen(pack.name) })
        }
    }
}

/** What follows the packs: how their paging is going, or that there are none. */
private fun LazyListScope.packsFooter(packs: LazyPagingItems<AdminEmojiPack>) {
    // The shared footer has an empty message of its own, so an empty list gets only this one.
    if (packs.loadState.refresh is LoadState.NotLoading && packs.itemCount == 0) {
        item(key = EMPTY_KEY) {
            Text(
                text = stringResource(R.string.admin_emoji_packs_empty),
                modifier = Modifier.padding(SCREEN_PADDING),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    } else {
        pagedListFooter(packs)
    }
}
