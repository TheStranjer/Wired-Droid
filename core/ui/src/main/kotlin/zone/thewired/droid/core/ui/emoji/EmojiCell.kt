package zone.thewired.droid.core.ui.emoji

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.ui.R

/** The width of one cell at the normal font size, and the least a touch target may be. */
internal val CELL_SIZE = 48.dp

/** The size of a custom emoji's image inside its cell. */
private val CUSTOM_IMAGE_SIZE = 32.dp

/** The size of a Unicode emoji inside its cell. */
private val UNICODE_FONT_SIZE = 28.sp

/** A group's heading, announced as a heading. */
@Composable
internal fun SectionHeading(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        modifier = modifier.padding(vertical = 8.dp).semantics { heading() },
        color = WiredTheme.colors.dim,
        style = MaterialTheme.typography.labelLarge,
    )
}

/**
 * One button, 48dp at the normal font size and larger as the font grows, that sends [choice] to [onPick]:
 * a custom emoji as its image, a Unicode emoji as text. When [choice] has skin tones, a long press sends it to
 * [onLongPress], if there is one.
 */
@Composable
internal fun EmojiCell(
    choice: EmojiChoice,
    cellSize: Dp,
    onPick: (EmojiChoice) -> Unit,
    modifier: Modifier = Modifier,
    onLongPress: ((EmojiChoice) -> Unit)? = null,
) {
    val toneLabel = stringResource(R.string.emoji_picker_choose_tone)
    val clicks =
        if (onLongPress != null && choice.skinTones.isNotEmpty()) {
            Modifier.combinedClickable(
                role = Role.Button,
                onLongClickLabel = toneLabel,
                onLongClick = { onLongPress(choice) },
                onClick = { onPick(choice) },
            )
        } else {
            Modifier.clickable(role = Role.Button) { onPick(choice) }
        }
    Box(
        modifier = modifier.size(cellSize).then(clicks),
        contentAlignment = Alignment.Center,
    ) {
        val url = choice.url
        if (url == null) {
            Text(
                text = choice.emoji,
                modifier = Modifier.semantics { contentDescription = choice.name ?: choice.emoji },
                fontSize = UNICODE_FONT_SIZE,
            )
        } else {
            AsyncImage(
                model = url,
                contentDescription = ":${choice.emoji}:",
                modifier = Modifier.size(CUSTOM_IMAGE_SIZE * (cellSize / CELL_SIZE)),
            )
        }
    }
}
