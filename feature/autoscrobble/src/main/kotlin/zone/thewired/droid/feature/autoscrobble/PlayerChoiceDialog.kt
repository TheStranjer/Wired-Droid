package zone.thewired.droid.feature.autoscrobble

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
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

/** The space between the body text and the players. */
private val OPTION_GAP = 8.dp

/** The pop-up that asks which of [state]'s players counts; [onChoose] gets the package picked. */
@Composable
internal fun PlayerChoiceDialog(
    state: PlayerChoiceUiState,
    onChoose: (String) -> Unit,
    onNotNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OverlayPresence()
    WiredAlertDialog(
        // Tapping outside or going back counts as "not now".
        onDismissRequest = onNotNow,
        // The players are the choices.
        confirmButton = {},
        modifier = modifier,
        dismissButton = {
            BracketButton(label = stringResource(R.string.autoscrobble_choice_not_now), onClick = onNotNow)
        },
        title = { PromptHeader(title = stringResource(R.string.autoscrobble_choice_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(OPTION_GAP),
            ) {
                Text(
                    text = stringResource(R.string.autoscrobble_choice_body),
                    color = WiredTheme.colors.foreground,
                    style = MaterialTheme.typography.bodyMedium,
                )
                state.options.forEach { option ->
                    BracketButton(
                        label = option.label,
                        onClick = { onChoose(option.packageName) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
    )
}
