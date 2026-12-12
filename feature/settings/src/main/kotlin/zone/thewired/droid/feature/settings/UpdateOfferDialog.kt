package zone.thewired.droid.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.component.WiredAlertDialog
import zone.thewired.droid.core.designsystem.overlay.OverlayPresence
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.update.LatestRelease

/** The tallest the release notes grow before they scroll. */
private val NOTES_MAX_HEIGHT = 240.dp

/**
 * Offers [release] with its notes: [onUpdate] installs it, [onSkip] never offers it again, and [onLater] puts it
 * off, as do the system back and a tap outside.
 */
@Composable
internal fun UpdateOfferDialog(
    release: LatestRelease,
    onUpdate: () -> Unit,
    onLater: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OverlayPresence()
    WiredAlertDialog(
        onDismissRequest = onLater,
        confirmButton = {
            BracketButton(label = stringResource(R.string.update_offer_install), onClick = onUpdate)
        },
        modifier = modifier,
        dismissButton = {
            Row {
                BracketButton(label = stringResource(R.string.update_offer_skip), onClick = onSkip)
                BracketButton(label = stringResource(R.string.update_offer_later), onClick = onLater)
            }
        },
        title = {
            PromptHeader(title = stringResource(R.string.update_offer_title, release.version.name))
        },
        text = { ReleaseNotes(notes = release.notes) },
    )
}

/** The [notes] of a release, scrolling when long; a stock sentence when there are none. */
@Composable
private fun ReleaseNotes(
    notes: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.heightIn(max = NOTES_MAX_HEIGHT).verticalScroll(rememberScrollState())) {
        Text(
            text = notes.ifBlank { stringResource(R.string.update_offer_no_notes) },
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
