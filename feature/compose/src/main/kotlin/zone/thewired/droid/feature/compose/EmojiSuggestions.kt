package zone.thewired.droid.feature.compose

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.ui.account.LocalCustomEmojis

/** The height of one suggestion, the smallest comfortable touch target. */
private val SUGGESTION_HEIGHT = 48.dp

/** The size of a suggestion's image. */
private val SUGGESTION_IMAGE_SIZE = 32.dp

/** The space between a suggestion's image and its shortcode, and around it. */
private val SUGGESTION_GAP = 4.dp

/**
 * A row of custom emoji matching the `:shortcode` being typed in [text] before the cursor; tapping one
 * completes it. It draws nothing when no query is being typed or nothing matches.
 */
@Composable
internal fun EmojiSuggestions(
    text: TextFieldState,
    modifier: Modifier = Modifier,
) {
    val selection = text.selection
    val query = if (selection.collapsed) shortcodeQuery(text.text, selection.start) else null
    val suggestions = query?.let { suggestEmoji(LocalCustomEmojis.current.custom, it.fragment) }.orEmpty()
    if (query != null && suggestions.isNotEmpty()) {
        LazyRow(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(SUGGESTION_GAP),
        ) {
            items(items = suggestions, key = { it.shortcode }) { emoji ->
                Suggestion(emoji = emoji, onClick = { text.completeShortcode(query, emoji) })
            }
        }
    }
}

/** One suggested [emoji]: its image and shortcode, which [onClick] completes. */
@Composable
private fun Suggestion(
    emoji: CustomEmoji,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .heightIn(min = SUGGESTION_HEIGHT)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = SUGGESTION_GAP),
        horizontalArrangement = Arrangement.spacedBy(SUGGESTION_GAP),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = emoji.url,
            contentDescription = ":${emoji.shortcode}:",
            modifier = Modifier.size(SUGGESTION_IMAGE_SIZE),
        )
        Text(
            text = ":${emoji.shortcode}:",
            color = WiredTheme.colors.accent,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}
