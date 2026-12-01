package zone.thewired.droid.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Profile
import zone.thewired.droid.core.model.ProfileField
import zone.thewired.droid.core.ui.richtext.RichLink
import zone.thewired.droid.core.ui.richtext.RichText
import zone.thewired.droid.core.ui.text.EmojiSet
import zone.thewired.droid.core.ui.text.EmojiText

/** The share of a row that its name takes; the value takes the rest. */
private const val NAME_WEIGHT = 0.35f

/** The share of a row that its value takes. */
private const val VALUE_WEIGHT = 1f - NAME_WEIGHT

/** The gap between a field's name and its value. */
private val FIELD_GAP = 8.dp

/** The glyph that marks a verified value. */
private const val VERIFIED_GLYPH = "✓"

/** The labelled fields of [profile] as rows of a name and a value; nothing when it has none. */
@Composable
internal fun ProfileFields(
    profile: Profile,
    onLinkClick: (RichLink) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (profile.fields.isNotEmpty()) {
        Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(FIELD_GAP)) {
            profile.fields.forEach { field ->
                FieldRow(field = field, author = profile.author, onLinkClick = onLinkClick)
            }
        }
    }
}

/** One field: its name in the monospace face, then its value, which is hostile HTML, as rich text. */
@Composable
private fun FieldRow(
    field: ProfileField,
    author: Author,
    onLinkClick: (RichLink) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(FIELD_GAP)) {
        EmojiText(
            text = field.name,
            emojis = remember(author.emojis) { EmojiSet(author.emojis) },
            modifier = Modifier.weight(NAME_WEIGHT),
            color = WiredTheme.colors.dim,
            style = MaterialTheme.typography.labelMedium,
        )
        Row(modifier = Modifier.weight(VALUE_WEIGHT), horizontalArrangement = Arrangement.spacedBy(FIELD_GAP)) {
            RichText(
                content = rememberRichContent(html = field.value, author = author),
                onLinkClick = onLinkClick,
                modifier = Modifier.weight(weight = 1f, fill = false),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (field.verifiedAt != null) {
                val description = stringResource(R.string.profile_verified)
                Text(
                    text = VERIFIED_GLYPH,
                    modifier = Modifier.padding(start = FIELD_GAP).semantics { contentDescription = description },
                    color = WiredTheme.colors.ok,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}
