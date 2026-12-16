package zone.thewired.droid.core.ui.emoji

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.component.WiredModalBottomSheet
import zone.thewired.droid.core.designsystem.overlay.OverlayPresence
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.emoji.EmojiCatalog
import zone.thewired.droid.core.emoji.EmojiGroup
import zone.thewired.droid.core.emoji.UnicodeEmoji
import zone.thewired.droid.core.ui.R
import zone.thewired.droid.core.ui.account.LocalCustomEmojis

/** The space at the sides of the picker's content. */
private val SHEET_PADDING = 16.dp

/**
 * A bottom sheet to pick one emoji: a search field, the emoji picked lately, the account's custom emoji (both from
 * [LocalCustomEmojis]) grouped by category, and every Unicode emoji the phone can draw. While the search is blank, a
 * row of tabs jumps between the groups; a long press on an emoji with skin tones offers them. [isCustomAllowed] false
 * hides custom emoji, for servers that only react with Unicode. [isRemoteAllowed] adds other instances' custom emoji,
 * grouped by domain after the standard ones, for reactions only. [onPick] gets the choice, which is also remembered
 * as a recent pick; [onDismiss] closes without one.
 *
 * [canDraw] says whether the phone can draw an emoji (tests pass `{ true }`). [loadDispatcher] is where the
 * catalog is read and filtered, off the main thread; tests pass a test dispatcher.
 */
@Composable
public fun EmojiPickerSheet(
    onPick: (EmojiChoice) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    isCustomAllowed: Boolean = true,
    isRemoteAllowed: Boolean = false,
    canDraw: (String) -> Boolean = ::hasGlyph,
    loadDispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    OverlayPresence()
    WiredModalBottomSheet(onDismissRequest = onDismiss, modifier = modifier) {
        EmojiPickerContent(
            isCustomAllowed = isCustomAllowed,
            isRemoteAllowed = isRemoteAllowed,
            onPick = onPick,
            canDraw = canDraw,
            loadDispatcher = loadDispatcher,
        )
    }
}

/**
 * What the sheet holds: the title, the search field and, under it, the emoji from [LocalCustomEmojis]
 * and the Unicode ones that [canDraw] accepts, read on [loadDispatcher].
 */
@Composable
internal fun EmojiPickerContent(
    isCustomAllowed: Boolean,
    onPick: (EmojiChoice) -> Unit,
    canDraw: (String) -> Boolean,
    loadDispatcher: CoroutineDispatcher,
    modifier: Modifier = Modifier,
    isRemoteAllowed: Boolean = false,
) {
    val shelf = LocalCustomEmojis.current
    val pick: (EmojiChoice) -> Unit = { choice ->
        shelf.onUsed(choice)
        onPick(choice)
    }
    val query = rememberTextFieldState()
    val text = query.text.toString()
    val unicode by produceState<List<UnicodeEmoji>?>(initialValue = null, canDraw, loadDispatcher) {
        value = withContext(loadDispatcher) { EmojiCatalog.shared.all.filter { canDraw(it.emoji) } }
    }
    val sections =
        remember(shelf.custom, shelf.remote, shelf.recent, unicode, text, isCustomAllowed, isRemoteAllowed) {
            SectionList(
                pickerSections(
                    emojis = shelf.custom,
                    remote = shelf.remote,
                    recent = shelf.recent,
                    unicode = unicode.orEmpty(),
                    query = text,
                    isCustomAllowed = isCustomAllowed,
                    isRemoteAllowed = isRemoteAllowed,
                ),
            )
        }
    Column(modifier = modifier.padding(horizontal = SHEET_PADDING)) {
        PromptHeader(title = stringResource(R.string.emoji_picker_title))
        OutlinedTextField(
            state = query,
            modifier = Modifier.fillMaxWidth(),
            lineLimits = TextFieldLineLimits.SingleLine,
            label = { Text(text = stringResource(R.string.emoji_picker_search)) },
            colors = pickerFieldColors(),
        )
        PickerResults(sections = sections, query = text, isLoaded = unicode != null, onPick = pick)
    }
}

/**
 * What is under the search field: the tabs while [query] is blank, the skin tones of the emoji last long-pressed,
 * and the grid of [sections], or, once [isLoaded], a line saying none match.
 */
@Composable
private fun PickerResults(
    sections: SectionList,
    query: String,
    isLoaded: Boolean,
    onPick: (EmojiChoice) -> Unit,
    modifier: Modifier = Modifier,
) {
    val gridState = rememberLazyGridState()
    val starts = remember(sections) { sectionStarts(sections.items) }
    val titles = TabTitles(sections.items.map { it.heading.title() })
    val selected by remember(starts) {
        derivedStateOf { sectionAt(starts = starts, firstVisible = gridState.firstVisibleItemIndex) }
    }
    val scope = rememberCoroutineScope()
    var toneOf by remember { mutableStateOf<EmojiChoice?>(null) }
    SideEffect(key1 = query) { toneOf = null }
    val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val cellSize = CELL_SIZE * scale
    Column(modifier = modifier) {
        if (query.isBlank() && sections.items.size > 1) {
            PickerTabs(
                sections = sections,
                titles = titles,
                selected = selected,
                onSelect = { index -> scope.launch { gridState.scrollToItem(starts[index]) } },
            )
        }
        toneOf?.let { SkinToneRow(choice = it, cellSize = cellSize, onPick = onPick) }
        if (sections.items.isNotEmpty()) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(cellSize),
                modifier = Modifier.fillMaxWidth(),
                state = gridState,
            ) {
                pickerItems(
                    sections = sections.items,
                    cellSize = cellSize,
                    onPick = onPick,
                    onLongPress = { toneOf = it },
                )
            }
        } else if (isLoaded) {
            Text(
                text = stringResource(R.string.emoji_picker_none),
                modifier = Modifier.padding(vertical = SHEET_PADDING),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.bodyMedium,
            )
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

/** Adds each of [sections] to the grid: a full-width heading, then its emoji as cells of [cellSize]. */
private fun LazyGridScope.pickerItems(
    sections: List<PickerSection>,
    cellSize: Dp,
    onPick: (EmojiChoice) -> Unit,
    onLongPress: (EmojiChoice) -> Unit,
) {
    sections.forEach { section ->
        item(span = { GridItemSpan(maxLineSpan) }) {
            SectionHeading(title = section.heading.title())
        }
        items(section.choices) { choice ->
            EmojiCell(choice = choice, cellSize = cellSize, onPick = onPick, onLongPress = onLongPress)
        }
    }
}

/** The heading of each standard group. */
private val GROUP_TITLES: Map<EmojiGroup, Int> =
    mapOf(
        EmojiGroup.SmileysEmotion to R.string.emoji_group_smileys,
        EmojiGroup.PeopleBody to R.string.emoji_group_people,
        EmojiGroup.AnimalsNature to R.string.emoji_group_nature,
        EmojiGroup.FoodDrink to R.string.emoji_group_food,
        EmojiGroup.TravelPlaces to R.string.emoji_group_travel,
        EmojiGroup.Activities to R.string.emoji_group_activities,
        EmojiGroup.Objects to R.string.emoji_group_objects,
        EmojiGroup.Symbols to R.string.emoji_group_symbols,
        EmojiGroup.Flags to R.string.emoji_group_flags,
    )

/** The words this heading is drawn with. */
@Composable
@ReadOnlyComposable
private fun PickerHeading.title(): String =
    // No subject: an exhaustive `when (this)` adds a throw on its closing brace, a line that never runs.
    when {
        this is PickerHeading.Custom -> category ?: stringResource(R.string.emoji_picker_custom)
        this is PickerHeading.Standard -> stringResource(GROUP_TITLES.getValue(group))
        this is PickerHeading.Recent -> stringResource(R.string.emoji_picker_recent)
        this is PickerHeading.Remote -> stringResource(R.string.emoji_picker_remote, domain)
        else -> stringResource(R.string.emoji_picker_matches)
    }
