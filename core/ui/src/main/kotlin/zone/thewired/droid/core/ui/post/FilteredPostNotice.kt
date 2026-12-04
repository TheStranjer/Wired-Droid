package zone.thewired.droid.core.ui.post

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.ui.R

/** The space around the notice's line. */
private val NOTICE_PADDING = 12.dp

/** The gap between the notice's text and its button. */
private val NOTICE_GAP = 8.dp

/** The width of the divider under the notice. */
private val NOTICE_DIVIDER = 1.dp

/**
 * What stands in for a post a warning filter matched: one line naming the filter's [title] and a button that
 * shows the post anyway ([onShow]), with the same divider under it as a card.
 */
@Composable
internal fun FilteredPostNotice(
    title: String,
    onShow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(NOTICE_PADDING),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NOTICE_GAP),
        ) {
            Text(
                text = stringResource(R.string.post_filtered, title),
                modifier = Modifier.weight(1f),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.labelMedium,
            )
            BracketButton(label = stringResource(R.string.post_show_more), onClick = onShow)
        }
        HorizontalDivider(thickness = NOTICE_DIVIDER, color = WiredTheme.colors.borderIdle)
    }
}
