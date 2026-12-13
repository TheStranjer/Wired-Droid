package zone.thewired.droid.feature.admin.emoji

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminEmojiPack
import zone.thewired.droid.feature.admin.R

/** The smallest a row is, so it is always big enough to tap. */
private val MIN_ROW_HEIGHT = 48.dp

/** The space at the sides of a row. */
private val ROW_SIDE_PADDING = 16.dp

/** The space above and below a row. */
private val ROW_END_PADDING = 8.dp

/** How many lines of the pack's description a row shows. */
private const val DESCRIPTION_LINES = 2

/**
 * One pack in the list: its name, a tag when it is shared, how many emoji it holds and its description. The whole
 * row is one button that opens it.
 */
@Composable
internal fun PackRow(
    pack: AdminEmojiPack,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val openLabel = stringResource(R.string.admin_emoji_open_pack, pack.name)
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = MIN_ROW_HEIGHT)
                .clickable(onClickLabel = openLabel, onClick = onOpen)
                .padding(horizontal = ROW_SIDE_PADDING, vertical = ROW_END_PADDING),
    ) {
        Row {
            Text(
                text = pack.name,
                modifier = Modifier.weight(1f),
                color = WiredTheme.colors.accent,
                style = MaterialTheme.typography.titleSmall,
            )
            if (pack.metadata.isShared) {
                Text(
                    text = stringResource(R.string.admin_emoji_shared),
                    color = WiredTheme.colors.dim,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        Text(
            text =
                pluralStringResource(
                    id = R.plurals.admin_emoji_count,
                    count = pack.emojiCount,
                    pack.emojiCount,
                ),
            color = WiredTheme.colors.dim,
            style = MaterialTheme.typography.labelMedium,
        )
        // The description is plain text, never markup.
        if (pack.metadata.description.isNotBlank()) {
            Text(
                text = pack.metadata.description,
                color = WiredTheme.colors.foreground,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = DESCRIPTION_LINES,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
