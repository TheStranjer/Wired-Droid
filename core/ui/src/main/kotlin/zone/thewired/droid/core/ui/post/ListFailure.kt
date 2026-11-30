package zone.thewired.droid.core.ui.post

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.ui.R

/** The space around the message. */
private val FAILURE_PADDING = 16.dp

/** The gap between the message and the button. */
private val FAILURE_GAP = 8.dp

/** What went wrong with a load, in a word, and a button to try again through [onRetry]. */
@Composable
public fun ListFailure(
    error: SessionError,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(FAILURE_PADDING),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(FAILURE_GAP),
    ) {
        Text(
            text = stringResource(R.string.list_error, error.label()),
            color = WiredTheme.colors.dim,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
        )
        BracketButton(label = stringResource(R.string.list_retry), onClick = onRetry)
    }
}
