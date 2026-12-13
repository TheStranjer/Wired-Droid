package zone.thewired.droid.feature.admin.emoji

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminPackEmoji
import zone.thewired.droid.feature.admin.R

/** The smallest a row is. */
private val MIN_EMOJI_ROW_HEIGHT = 48.dp

/** The space at the sides of a row. */
private val EMOJI_ROW_SIDE_PADDING = 16.dp

/** The space between the image and the names. */
private val NAME_SIDE_PADDING = 8.dp

/** How wide and tall the emoji is drawn. */
private val EMOJI_SIZE = 32.dp

/** What a row is asking before it acts. */
private enum class EmojiQuestion {
    /** The new shortcode. */
    Rename,

    /** Whether to delete the emoji. */
    Delete,
}

/** One emoji: its image, `:shortcode:`, its file name, and rename and delete buttons that ask first. */
@Composable
internal fun EmojiRow(
    emoji: AdminPackEmoji,
    isBusy: Boolean,
    onRename: (AdminPackEmoji, String) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var asking by rememberSaveable { mutableStateOf<EmojiQuestion?>(null) }
    val name = stringResource(R.string.admin_emoji_image, emoji.shortcode)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = MIN_EMOJI_ROW_HEIGHT)
                .padding(horizontal = EMOJI_ROW_SIDE_PADDING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(model = emoji.url, contentDescription = name, modifier = Modifier.size(EMOJI_SIZE))
        Column(modifier = Modifier.weight(1f).padding(horizontal = NAME_SIDE_PADDING)) {
            Text(text = name, color = WiredTheme.colors.accent, style = MaterialTheme.typography.titleSmall)
            Text(text = emoji.fileName, color = WiredTheme.colors.dim, style = MaterialTheme.typography.labelMedium)
        }
        BracketButton(
            label = stringResource(R.string.admin_emoji_rename),
            onClick = { asking = EmojiQuestion.Rename },
            enabled = !isBusy,
        )
        BracketButton(
            label = stringResource(R.string.admin_emoji_delete),
            onClick = { asking = EmojiQuestion.Delete },
            enabled = !isBusy,
        )
        asking?.let { question ->
            EmojiQuestionDialog(
                question = question,
                emoji = emoji,
                onRename = onRename,
                onDelete = onDelete,
                onClose = { asking = null },
            )
        }
    }
}

/** The dialog that puts [question] about [emoji]; an answer runs [onRename] or [onDelete], then [onClose]. */
@Composable
private fun EmojiQuestionDialog(
    question: EmojiQuestion,
    emoji: AdminPackEmoji,
    onRename: (AdminPackEmoji, String) -> Unit,
    onDelete: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Not a `when`: the branch the compiler adds for an unknown entry could never run in a test.
    if (question == EmojiQuestion.Rename) {
        RenameEmojiDialog(
            shortcode = emoji.shortcode,
            onRename = { shortcode ->
                onRename(emoji, shortcode)
                onClose()
            },
            onDismiss = onClose,
            modifier = modifier,
        )
    } else {
        DeleteEmojiDialog(
            shortcode = emoji.shortcode,
            onConfirm = {
                onDelete(emoji.shortcode)
                onClose()
            },
            onDismiss = onClose,
            modifier = modifier,
        )
    }
}
