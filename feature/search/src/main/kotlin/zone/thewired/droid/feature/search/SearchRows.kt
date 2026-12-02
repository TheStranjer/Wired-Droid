package zone.thewired.droid.feature.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** The space around the text of a row. */
private val ROW_PADDING = 12.dp

/** The text shown in front of a hashtag's name. */
private const val HASH = "#"

/** One found hashtag, written `#name`, which opens its timeline when tapped. */
@Composable
internal fun HashtagRow(
    name: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Text(
        text = "$HASH$name",
        modifier =
            modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = ROW_PADDING, vertical = ROW_PADDING / 2),
        color = WiredTheme.colors.foreground,
        style = MaterialTheme.typography.labelLarge,
    )
}

/** The message for a search that found nothing. */
@Composable
internal fun NothingRow(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier.fillMaxWidth().padding(ROW_PADDING),
        color = WiredTheme.colors.dim,
        style = MaterialTheme.typography.labelLarge,
        textAlign = TextAlign.Center,
    )
}
