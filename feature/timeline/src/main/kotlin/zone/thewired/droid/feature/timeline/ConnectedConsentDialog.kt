package zone.thewired.droid.feature.timeline

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.component.WiredAlertDialog
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.session.ConnectedConsent

/** The least height of one choice: a full touch target. */
private val CHOICE_HEIGHT = 48.dp

/** The space between choices, and between a choice's radio button and its words. */
private val CHOICE_SPACING = 8.dp

/**
 * The question of how far to opt in to Connected, one radio button per offered choice with Connected chosen.
 * Saving calls [onChoose] with the chosen one; "later", back and a tap outside call [onPostpone].
 */
@Composable
internal fun ConnectedConsentDialog(
    onChoose: (ConnectedConsent) -> Unit,
    onPostpone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var chosen by rememberSaveable { mutableStateOf(ConnectedConsent.Connected) }
    WiredAlertDialog(
        onDismissRequest = onPostpone,
        confirmButton = {
            BracketButton(label = stringResource(R.string.timeline_consent_save), onClick = { onChoose(chosen) })
        },
        modifier = modifier,
        dismissButton = {
            BracketButton(label = stringResource(R.string.timeline_consent_later), onClick = onPostpone)
        },
        title = { PromptHeader(title = stringResource(R.string.timeline_consent_title)) },
        text = { ConsentChoices(chosen = chosen, onSelect = { chosen = it }) },
    )
}

/** What the question says and the choices, with [chosen] marked; scrolls on a short screen. */
@Composable
private fun ConsentChoices(
    chosen: ConnectedConsent,
    onSelect: (ConnectedConsent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(CHOICE_SPACING),
    ) {
        Text(
            text = stringResource(R.string.timeline_consent_intro),
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.bodyMedium,
        )
        OFFERED_CONSENTS.forEach { consent ->
            ConsentChoice(consent = consent, isSelected = consent == chosen, onClick = { onSelect(consent) })
        }
    }
}

/** The radio button of [consent], with its name and what it means. */
@Composable
private fun ConsentChoice(
    consent: ConnectedConsent,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = CHOICE_HEIGHT)
                .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(CHOICE_SPACING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = isSelected, onClick = null)
        Column {
            Text(
                text = stringResource(consent.nameRes()),
                color = WiredTheme.colors.accent,
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = stringResource(consent.explanationRes()),
                color = WiredTheme.colors.foreground,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/** The string that names this choice. */
internal fun ConnectedConsent.nameRes(): Int =
    when (this) {
        ConnectedConsent.Off -> R.string.timeline_consent_off
        ConnectedConsent.Connected -> R.string.timeline_connected
        ConnectedConsent.Learning -> R.string.timeline_consent_learning
        ConnectedConsent.Device -> R.string.timeline_consent_device
    }

/** The string that says what this choice means. */
internal fun ConnectedConsent.explanationRes(): Int =
    when (this) {
        ConnectedConsent.Off -> R.string.timeline_consent_off_body
        ConnectedConsent.Connected -> R.string.timeline_consent_connected_body
        ConnectedConsent.Learning -> R.string.timeline_consent_learning_body
        ConnectedConsent.Device -> R.string.timeline_consent_device_body
    }
