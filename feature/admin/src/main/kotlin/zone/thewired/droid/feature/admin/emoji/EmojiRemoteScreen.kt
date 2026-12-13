package zone.thewired.droid.feature.admin.emoji

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminEmojiPack
import zone.thewired.droid.core.ui.post.pagedListFooter
import zone.thewired.droid.feature.admin.R

/** The space around the messages that stand in for the packs. */
private val MESSAGE_PADDING = 16.dp

/** The key of the row that says the server shares no packs. */
private const val EMPTY_KEY = "wired:admin-emoji-remote:empty"

/** Gets packs: browse and download another server's, import those on disk, or upload a zip. */
@Composable
public fun EmojiRemoteScreen(
    state: EmojiRemoteUiState,
    serverField: TextFieldState,
    archiveName: TextFieldState,
    packs: LazyPagingItems<AdminEmojiPack>,
    actions: EmojiRemoteActions,
    modifier: Modifier = Modifier,
    account: String? = null,
) {
    val listState = rememberLazyListState()
    NoticeReveal(state = state, listState = listState)
    Column(modifier = modifier.fillMaxSize().background(WiredTheme.colors.background).safeDrawingPadding()) {
        ScreenHeader(
            title = stringResource(R.string.admin_emoji_get_packs),
            onBack = actions.onBack,
            account = account,
        )
        LazyColumn(modifier = Modifier.weight(1f), state = listState) {
            item { EmojiRemoteNotices(state = state, onDismiss = actions.onDismiss) }
            item { DiskSection(isBusy = state.isBusy, onImport = actions.onImport) }
            item { ZipSection(archiveName = archiveName, isBusy = state.isBusy, onPick = actions.onUploadArchive) }
            item { ServerSection(serverField = serverField, onBrowse = actions.onBrowse) }
            if (state.server == null) {
                item { Message(text = stringResource(R.string.admin_emoji_remote_hint)) }
            } else {
                remotePacks(packs = packs, isBusy = state.isBusy, onDownload = actions.onDownload)
            }
        }
    }
}

/** The packs the browsed server shares, then how their paging is going, or that there are none. */
private fun LazyListScope.remotePacks(
    packs: LazyPagingItems<AdminEmojiPack>,
    isBusy: Boolean,
    onDownload: (AdminEmojiPack, String) -> Unit,
) {
    items(count = packs.itemCount, key = packs.itemKey { it.name }) { index ->
        packs[index]?.let { pack ->
            RemotePackRow(pack = pack, isBusy = isBusy, onDownload = onDownload)
        }
    }
    // The shared footer has an empty message of its own, so an empty list gets only this one.
    if (packs.loadState.refresh is LoadState.NotLoading && packs.itemCount == 0) {
        item(key = EMPTY_KEY) { Message(text = stringResource(R.string.admin_emoji_remote_empty)) }
    } else {
        pagedListFooter(packs)
    }
}

/** A dim sentence where the packs would be. */
@Composable
private fun Message(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier.padding(MESSAGE_PADDING),
        color = WiredTheme.colors.dim,
        style = MaterialTheme.typography.bodyMedium,
    )
}
