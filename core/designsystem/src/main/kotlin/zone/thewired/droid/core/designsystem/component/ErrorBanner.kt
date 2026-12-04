package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.R
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** The width of the banner's border. */
private val BORDER_WIDTH = 1.dp

/** The room between the banner's edge and what it holds. */
private val BANNER_PADDING = 8.dp

/**
 * A failure shown inline: [message] in the body face and the error colour, on the bar background inside a
 * thin error-coloured border, with a `[retry]` button when [onRetry] is given and a `[dismiss]` button when
 * [onDismiss] is given. Screen readers hear the message as soon as it appears or changes (a polite live
 * region) and each button by its label. [retryLabel] is the label of the retry button; `retry` when null.
 */
@Composable
public fun ErrorBanner(
    message: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    retryLabel: String? = null,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .border(width = BORDER_WIDTH, color = WiredTheme.colors.error)
                .background(WiredTheme.colors.barBackground)
                .padding(horizontal = BANNER_PADDING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = message,
            modifier =
                Modifier
                    .weight(1f)
                    .padding(vertical = BANNER_PADDING)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            color = WiredTheme.colors.error,
            style = MaterialTheme.typography.bodyMedium,
        )
        onRetry?.let { BracketButton(label = retryLabel ?: stringResource(R.string.banner_retry), onClick = it) }
        onDismiss?.let { BracketButton(label = stringResource(R.string.banner_dismiss), onClick = it) }
    }
}
