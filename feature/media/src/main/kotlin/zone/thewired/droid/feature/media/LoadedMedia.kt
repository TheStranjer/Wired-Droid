package zone.thewired.droid.feature.media

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.designsystem.R as DesignR

/** The share of the screen's height the description may take before it scrolls. */
private const val DESCRIPTION_MAX_SHARE = 0.3f

/** The space around the description. */
private val DESCRIPTION_PADDING = 12.dp

/** Names the pager of the viewer in tests. */
internal const val MEDIA_PAGER_TAG = "media-pager"

/**
 * The viewer of a post's media: a top bar that counts the pages and shows the active account's
 * [accountHandle], a pager that starts at the attachment [state] names, and the description of the shown
 * attachment under it.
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
    BoxWithConstraints(modifier = modifier) {
        val maxDescriptionHeight = maxHeight * DESCRIPTION_MAX_SHARE
        Column(modifier = Modifier.fillMaxSize()) {
            MediaTopBar(
                onClose = onClose,
                accountHandle = accountHandle,
                position = stringResource(R.string.media_position, pager.currentPage + 1, media.size),
            )
            HorizontalPager(
                state = pager,
                modifier = Modifier.weight(1f).fillMaxWidth().testTag(MEDIA_PAGER_TAG),
            ) { page ->
                MediaPage(media = media[page], playerFactory = playerFactory)
            }
            Text(
                text = media[pager.currentPage].description ?: stringResource(DesignR.string.media_no_description),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxDescriptionHeight)
                        .verticalScroll(rememberScrollState())
                        .padding(DESCRIPTION_PADDING),
                color = WiredTheme.colors.foreground,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
