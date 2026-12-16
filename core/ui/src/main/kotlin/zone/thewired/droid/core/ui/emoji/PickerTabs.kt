package zone.thewired.droid.core.ui.emoji

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** The test tag of the row of tabs. */
internal const val PICKER_TABS_TAG = "emoji-picker-tabs"

/** The least width and height of a tab, as a touch target. */
private val TAB_SIZE = 48.dp

/** The size of a custom emoji's image on its tab. */
private val TAB_IMAGE_SIZE = 24.dp

/** The size of a Unicode emoji on its tab. */
private val TAB_FONT_SIZE = 20.sp

/** The thickness of the line under the selected tab. */
private val TAB_MARK_HEIGHT = 2.dp

/**
 * The grid position of each section's heading in [sections]: each section takes its heading plus one cell per emoji.
 */
internal fun sectionStarts(sections: List<PickerSection>): List<Int> =
    sections.runningFold(0) { start, section -> start + 1 + section.choices.size }.dropLast(1)

/** The index of the section shown at the grid position [firstVisible], given their [starts]; 0 before the first. */
internal fun sectionAt(
    starts: List<Int>,
    firstVisible: Int,
): Int = starts.indexOfLast { it <= firstVisible }.coerceAtLeast(0)

/**
 * A row of tabs, one per section of [sections], each showing the section's first emoji and named by its [titles]
 * entry; the [selected] one is marked, and [onSelect] gets the index of the one tapped.
 */
@Composable
internal fun PickerTabs(
    sections: SectionList,
    titles: TabTitles,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(modifier = modifier.testTag(PICKER_TABS_TAG)) {
        itemsIndexed(sections.items) { index, section ->
            PickerTab(
                choice = section.choices.first(),
                title = titles.items[index],
                isSelected = index == selected,
                onClick = { onSelect(index) },
            )
        }
    }
}

/** One tab showing [choice], named [title], and underlined when [isSelected]. */
@Composable
private fun PickerTab(
    choice: EmojiChoice,
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .sizeIn(minWidth = TAB_SIZE, minHeight = TAB_SIZE)
                .clickable(role = Role.Tab, onClickLabel = null, onClick = onClick)
                .semantics {
                    contentDescription = title
                    this.selected = isSelected
                },
        contentAlignment = Alignment.Center,
    ) {
        if (choice.url == null) {
            Text(text = choice.emoji, fontSize = TAB_FONT_SIZE)
        } else {
            AsyncImage(model = choice.url, contentDescription = null, modifier = Modifier.size(TAB_IMAGE_SIZE))
        }
        if (isSelected) {
            Box(
                modifier =
                    Modifier
                        .matchParentSize()
                        .wrapContentHeight(Alignment.Bottom)
                        .height(TAB_MARK_HEIGHT)
                        .background(WiredTheme.colors.accent),
            )
        }
    }
}
