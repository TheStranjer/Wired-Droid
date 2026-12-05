package zone.thewired.droid.core.ui.emoji

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.overlay.OverlayPresence
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.ui.R
import zone.thewired.droid.core.ui.account.LocalCustomEmojis

/** The space at the sides of the picker's content. */
private val SHEET_PADDING = 16.dp

/**
 * A bottom sheet to pick one emoji: a search field, the account's custom emoji (from [LocalCustomEmojis])
 * grouped by category, and common Unicode emoji. [isCustomAllowed] false hides custom emoji, for servers
 * that only react with Unicode. [onPick] gets the choice; [onDismiss] closes without one.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun EmojiPickerSheet(
    onPick: (EmojiChoice) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    isCustomAllowed: Boolean = true,
) {
    OverlayPresence()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        containerColor = WiredTheme.colors.barBackground,
    ) {
        EmojiPickerContent(isCustomAllowed = isCustomAllowed, onPick = onPick)
    }
}

/**
 * What the sheet holds: the title, the search field and the grid of the emoji from [LocalCustomEmojis]
 * and the standard ones, or a line saying none match.
 */
@Composable
internal fun EmojiPickerContent(
    isCustomAllowed: Boolean,
    onPick: (EmojiChoice) -> Unit,
    modifier: Modifier = Modifier,
) {
    val emojis = LocalCustomEmojis.current
    val query = rememberTextFieldState()
    val text = query.text.toString()
    val sections = remember(emojis, text, isCustomAllowed) { pickerSections(emojis, text, isCustomAllowed) }
    val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val cellSize = CELL_SIZE * scale
    Column(modifier = modifier.padding(horizontal = SHEET_PADDING)) {
        PromptHeader(title = stringResource(R.string.emoji_picker_title))
        OutlinedTextField(
            state = query,
            modifier = Modifier.fillMaxWidth(),
            lineLimits = TextFieldLineLimits.SingleLine,
            label = { Text(text = stringResource(R.string.emoji_picker_search)) },
            colors = pickerFieldColors(),
        )
        if (sections.isEmpty()) {
            Text(
                text = stringResource(R.string.emoji_picker_none),
                modifier = Modifier.padding(vertical = SHEET_PADDING),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            LazyVerticalGrid(columns = GridCells.Adaptive(cellSize), modifier = Modifier.fillMaxWidth()) {
                pickerItems(sections = sections, cellSize = cellSize, onPick = onPick)
            }
        }
    }
}

/** The search field's colours, the same as the app's other fields. */
@Composable
private fun pickerFieldColors(): TextFieldColors =
    OutlinedTextFieldDefaults.colors(
        focusedTextColor = WiredTheme.colors.foreground,
        unfocusedTextColor = WiredTheme.colors.foreground,
        focusedBorderColor = WiredTheme.colors.borderFocus,
        unfocusedBorderColor = WiredTheme.colors.borderIdle,
        focusedLabelColor = WiredTheme.colors.accent,
        unfocusedLabelColor = WiredTheme.colors.dim,
        cursorColor = WiredTheme.colors.accent,
    )

/** The width of one cell at the normal font size, and the least a touch target may be. */
private val CELL_SIZE = 48.dp

/** The size of a custom emoji's image inside its cell. */
private val CUSTOM_IMAGE_SIZE = 32.dp

/** The size of a Unicode emoji inside its cell. */
private val UNICODE_FONT_SIZE = 28.sp

/** Adds each of [sections] to the grid: a full-width heading, then its emoji as cells of [cellSize]. */
private fun LazyGridScope.pickerItems(
    sections: List<PickerSection>,
    cellSize: Dp,
    onPick: (EmojiChoice) -> Unit,
) {
    sections.forEach { section ->
        item(span = { GridItemSpan(maxLineSpan) }) {
            SectionHeading(title = section.heading())
        }
        items(section.choices) { choice -> EmojiCell(choice = choice, cellSize = cellSize, onPick = onPick) }
    }
}

/** The heading of this section: its title, or the custom or standard heading when it has none. */
@Composable
@ReadOnlyComposable
private fun PickerSection.heading(): String =
    title
        ?: if (choices.all { it.url == null }) {
            stringResource(R.string.emoji_picker_standard)
        } else {
            stringResource(R.string.emoji_picker_custom)
        }

/** A group's heading, announced as a heading. */
@Composable
private fun SectionHeading(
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
 * a custom emoji as its image, a Unicode emoji as text.
 */
@Composable
private fun EmojiCell(
    choice: EmojiChoice,
    cellSize: Dp,
    onPick: (EmojiChoice) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.size(cellSize).clickable(role = Role.Button) { onPick(choice) },
        contentAlignment = Alignment.Center,
    ) {
        val url = choice.url
        if (url == null) {
            Text(
                text = choice.emoji,
                modifier = Modifier.semantics { contentDescription = choice.emoji },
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
