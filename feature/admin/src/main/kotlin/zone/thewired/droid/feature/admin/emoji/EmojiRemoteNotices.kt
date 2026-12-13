package zone.thewired.droid.feature.admin.emoji

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.ErrorBanner
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.feature.admin.R

/** The space beside a notice. */
private val NOTICE_SIDE_PADDING = 16.dp

/** The smallest a notice is, so it is always big enough to tap. */
private val MIN_NOTICE_HEIGHT = 48.dp

/** What went wrong and what was added or imported; tapping a notice or dismissing the banner calls [onDismiss]. */
@Composable
internal fun EmojiRemoteNotices(
    state: EmojiRemoteUiState,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val failure = state.problem?.let { stringResource(it.messageRes()) } ?: state.error?.reason()
    val added = state.added?.let { stringResource(R.string.admin_emoji_added, it) }
    val imported = state.imported?.let { importedText(names = it.joinToString(separator = ", ")) }
    Column(modifier = modifier.fillMaxWidth()) {
        failure?.let { ErrorBanner(message = it, onDismiss = onDismiss) }
        added?.let { Notice(text = it, onDismiss = onDismiss) }
        imported?.let { Notice(text = it, onDismiss = onDismiss) }
    }
}

/**
 * Scrolls [listState] back to its start, where the notices are, when [state] gets a new one, so what an action
 * led to is seen however far down the packs the reader was.
 */
@Composable
internal fun NoticeReveal(
    state: EmojiRemoteUiState,
    listState: LazyListState,
) {
    val notices = listOfNotNull(state.problem, state.error, state.added, state.imported)
    LaunchedEffect(notices) {
        if (notices.isNotEmpty()) listState.scrollToItem(index = 0)
    }
}

/** What an import registered: the listed [names], or that there was nothing new when none are listed. */
@Composable
@ReadOnlyComposable
private fun importedText(names: String): String =
    if (names.isEmpty()) {
        stringResource(R.string.admin_emoji_imported_none)
    } else {
        stringResource(R.string.admin_emoji_imported, names)
    }

/** A line of good news that goes away when tapped. */
@Composable
private fun Notice(
    text: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
