package zone.thewired.droid.feature.autoscrobble

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** The pop-up that asks whether to auto-scrobble, then for which accounts, as [state] says, through [actions]. */
@Composable
internal fun AutoScrobbleOfferDialog(
    state: AutoScrobbleOfferUiState,
    actions: AutoScrobbleOfferActions,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        // The question waits for an answer; backing out of the screen under it removes it.
        onDismissRequest = {},
        confirmButton = {
            if (state.isChoosingAccounts) {
                BracketButton(
                    label = stringResource(R.string.autoscrobble_offer_done),
                    onClick = actions.onConfirmAccounts,
                    enabled = state.accounts.any { it.isChosen },
                )
            } else {
                BracketButton(label = stringResource(R.string.autoscrobble_offer_yes), onClick = actions.onAccept)
            }
        },
        modifier = modifier,
        dismissButton = {
            if (state.isChoosingAccounts) {
                BracketButton(label = stringResource(R.string.autoscrobble_offer_back), onClick = actions.onBack)
            } else {
                BracketButton(label = stringResource(R.string.autoscrobble_offer_no), onClick = actions.onDecline)
            }
        },
        title = { PromptHeader(title = stringResource(R.string.autoscrobble_offer_title)) },
        text = {
            if (state.isChoosingAccounts) {
                OfferAccounts(state = state, onToggle = actions.onToggle)
            } else {
                // Scrolls too: at a large font size the question does not fit a short screen.
                OfferText(
                    text = stringResource(R.string.autoscrobble_offer_body),
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            }
        },
    )
}

/** The question of which of [state]'s accounts get listens, one checkbox each; scrolls on a short screen. */
@Composable
private fun OfferAccounts(
    state: AutoScrobbleOfferUiState,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.verticalScroll(rememberScrollState())) {
        OfferText(text = stringResource(R.string.autoscrobble_offer_accounts))
        state.accounts.forEach { account ->
            CheckboxRow(
                label = account.handle,
                isChecked = account.isChosen,
                onCheckedChange = { onToggle(account.key) },
            )
        }
    }
}

/** A paragraph of the offer, in the reading face. */
@Composable
private fun OfferText(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier,
        color = WiredTheme.colors.foreground,
        style = MaterialTheme.typography.bodyLarge,
    )
}
