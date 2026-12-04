package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.R
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** The room at the sides of the header and between its parts. */
private val HEADER_PADDING = 8.dp

/** The widest the account handle grows before it is cut short. */
private val ACCOUNT_MAX_WIDTH = 160.dp

/**
 * The heading of a screen: [title] as a prompt (`> title`, announced as a heading), with a back button in
 * front when [onBack] is given and the handle of the active [account] at the end when it is given, so the
 * reader always sees which account they act as. The caller handles the window insets.
 */
@Composable
public fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    account: String? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = HEADER_PADDING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        onBack?.let { GlyphButton(glyph = Glyph.Back, label = stringResource(R.string.header_back), onClick = it) }
        PromptHeader(title = title, modifier = Modifier.weight(1f).padding(horizontal = HEADER_PADDING))
        account?.let { handle ->
            Text(
                text = handle,
                modifier = Modifier.widthIn(max = ACCOUNT_MAX_WIDTH),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
