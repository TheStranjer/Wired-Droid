package zone.thewired.droid.core.ui.emoji

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import zone.thewired.droid.core.ui.R

/** The test tag of the row of skin tone cells. */
internal const val SKIN_TONE_ROW_TAG = "emoji-skin-tones"

/**
 * The plain emoji of [choice] and its skin tones as one row of cells, headed "skin tones"; tapping one sends it to
 * [onPick] as a Unicode choice with the same name. The row scrolls sideways when a large font makes it too wide.
 */
@Composable
internal fun SkinToneRow(
    choice: EmojiChoice,
    cellSize: Dp,
    onPick: (EmojiChoice) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        SectionHeading(title = stringResource(R.string.emoji_picker_skin_tones))
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()).testTag(SKIN_TONE_ROW_TAG)) {
            (listOf(choice.emoji) + choice.skinTones).forEach { tone ->
                EmojiCell(
                    choice = EmojiChoice(emoji = tone, url = null, name = choice.name),
                    cellSize = cellSize,
                    onPick = onPick,
                )
            }
        }
    }
}
