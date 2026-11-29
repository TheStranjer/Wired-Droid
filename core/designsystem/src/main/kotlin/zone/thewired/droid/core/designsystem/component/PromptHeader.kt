package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/**
 * A section heading drawn as a terminal prompt, `> title`, in the accent
 * colour and the monospace face. The `>` is decoration: screen readers hear
 * only [title], announced as a heading.
 */
@Composable
public fun PromptHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = "$PROMPT$title",
        modifier = modifier.padding(vertical = 8.dp).semantics(mergeDescendants = false) { heading() },
        color = WiredTheme.colors.accent,
        style = MaterialTheme.typography.titleMedium,
    )
}

private const val PROMPT = "> "
