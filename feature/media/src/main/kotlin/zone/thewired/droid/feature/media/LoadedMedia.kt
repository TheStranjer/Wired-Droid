package zone.thewired.droid.feature.media

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.GlyphButton
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.ui.media.MediaFileActions
import zone.thewired.droid.core.ui.media.MediaMenu
import zone.thewired.droid.core.ui.media.rememberMediaFileActions
import zone.thewired.droid.core.designsystem.R as DesignR

/** The share of the screen's height the description may take before it scrolls. */
private const val DESCRIPTION_MAX_SHARE = 0.3f

/** The space around the description. */
private val DESCRIPTION_PADDING = 12.dp

/** Names the pager of the viewer in tests. */
internal const val MEDIA_PAGER_TAG = "media-pager"

/**
 * The viewer of a post's media: a top bar that counts the pages, shows the active account's
 * [accountHandle] and offers to save the shown attachment or open its menu, a pager that starts at the
 * attachment [state] names, and the description of the shown attachment under it. A long press on a
 * picture opens the same menu.
 */
@Composable
internal fun LoadedMedia(
    state: MediaUiState.Loaded,
    onClose: () -> Unit,
    accountHandle: String?,
    modifier: Modifier = Modifier,
    playerFactory: PlayerFactory = ExoPlayerFactory,
) {
    val media = state.media
    val pager = rememberPagerState(initialPage = state.initialIndex) { media.size }
    val snackbar = remember { SnackbarHostState() }
    val files = rememberMediaFileActions(snackbar)
    var isMenuOpen by remember { mutableStateOf(false) }
    val current = media[pager.currentPage]
    BoxWithConstraints(modifier = modifier) {
        val maxDescriptionHeight = maxHeight * DESCRIPTION_MAX_SHARE
        Column(modifier = Modifier.fillMaxSize()) {
            MediaTopBar(
                onClose = onClose,
                accountHandle = accountHandle,
                position = stringResource(R.string.media_position, pager.currentPage + 1, media.size),
            ) {
                MediaActions(
                    media = current,
                    files = files,
                    onMenuChange = { isMenuOpen = it },
                    isMenuOpen = isMenuOpen,
                )
            }
            HorizontalPager(
                state = pager,
                modifier = Modifier.weight(1f).fillMaxWidth().testTag(MEDIA_PAGER_TAG),
            ) { page ->
                MediaPage(media = media[page], playerFactory = playerFactory, onLongPress = { isMenuOpen = true })
            }
            MediaDescription(description = current.description, maxHeight = maxDescriptionHeight)
        }
        SnackbarHost(hostState = snackbar, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

/**
 * The header's buttons for the shown attachment [media]: save it with [files], and open the menu of
 * everything else, which is shown while [isMenuOpen] and asks to be opened or closed through [onMenuChange].
 */
@Composable
private fun RowScope.MediaActions(
    media: MediaAttachment,
    files: MediaFileActions,
    onMenuChange: (Boolean) -> Unit,
    isMenuOpen: Boolean,
) {
    GlyphButton(glyph = Glyph.Download, label = stringResource(R.string.media_save), onClick = { files.save(media) })
    Box {
        GlyphButton(glyph = Glyph.More, label = stringResource(R.string.media_more), onClick = { onMenuChange(true) })
        MediaMenu(
            media = media,
            isOpen = isMenuOpen,
            onDismiss = { onMenuChange(false) },
            onSave = { files.save(media) },
            onShare = { files.share(media) },
        )
    }
}

/** The [description] of the shown attachment, or that it has none, scrolling past [maxHeight]. */
@Composable
private fun MediaDescription(
    description: String?,
    maxHeight: Dp,
    modifier: Modifier = Modifier,
) {
    Text(
        text = description ?: stringResource(DesignR.string.media_no_description),
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(max = maxHeight)
                .verticalScroll(rememberScrollState())
                .padding(DESCRIPTION_PADDING),
        color = WiredTheme.colors.foreground,
        style = MaterialTheme.typography.bodyMedium,
    )
}
