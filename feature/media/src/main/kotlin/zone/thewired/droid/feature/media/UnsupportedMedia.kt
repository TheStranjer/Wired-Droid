package zone.thewired.droid.feature.media

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.MediaAttachment

/** The space around the note of an unsupported page. */
private val NOTE_PADDING = 16.dp

/** The page of a file the viewer cannot show: a note and a button that opens the file's address in the browser. */
@Composable
internal fun UnsupportedMedia(
    media: MediaAttachment,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    var isOpenFailed by remember { mutableStateOf(false) }
    Column(
        modifier = modifier.fillMaxSize().padding(NOTE_PADDING),
        verticalArrangement = Arrangement.spacedBy(NOTE_PADDING, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.media_unsupported),
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.bodyLarge,
        )
        BracketButton(
            label = stringResource(R.string.media_open),
            onClick = { isOpenFailed = !uriHandler.tryOpen(media.url) },
        )
        if (isOpenFailed) {
            Text(
                text = stringResource(R.string.media_open_failed),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** Opens [url], and says whether anything could open it. */
private fun UriHandler.tryOpen(url: String): Boolean =
    try {
        openUri(url)
        true
    } catch (ignored: IllegalArgumentException) {
        false
    }
