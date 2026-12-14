package zone.thewired.droid.feature.settings.connected

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import zone.thewired.droid.core.protocol.session.ConnectedPreferences
import zone.thewired.droid.feature.settings.R
import zone.thewired.droid.feature.settings.SwitchRow

/** The choices of consent the settings offer, in order. */
internal val SETTINGS_CONSENTS: List<ConnectedConsent> =
    listOf(ConnectedConsent.Off, ConnectedConsent.Connected, ConnectedConsent.Learning, ConnectedConsent.Device)

/** The space between the parts of the section. */
private val SECTION_GAP = 8.dp

/**
 * How far the reader opted in to Connected, one radio row per choice of [SETTINGS_CONSENTS], then, when ranking
 * on the phone, whether its model is shared ([isModelShared]), then the language filter of [preferences];
 * changes go to [actions].
 */
@Composable
internal fun ConnectedPreferencesSection(
    preferences: ConnectedPreferences,
    actions: ConnectedWeightsActions,
    modifier: Modifier = Modifier,
    isModelShared: Boolean = false,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SECTION_GAP)) {
        PromptHeader(title = stringResource(R.string.connected_consent_title))
        SETTINGS_CONSENTS.forEach { consent ->
            ConsentChoice(
                consent = consent,
                isSelected = preferences.consent == consent,
                onSelect = { actions.onSetConsent(consent) },
            )
        }
        if (preferences.consent == ConnectedConsent.Off) {
            DimLine(text = stringResource(R.string.connected_consent_off_note))
        }
        if (preferences.consent == ConnectedConsent.Device) {
            SwitchRow(
                label = stringResource(R.string.connected_share_model),
                isChecked = isModelShared,
                onCheckedChange = actions.onSetModelShared,
            )
            DimLine(text = stringResource(R.string.connected_share_model_note))
        }
        PromptHeader(title = stringResource(R.string.connected_languages_title))
        SwitchRow(
            label = stringResource(R.string.connected_language_filter),
            isChecked = preferences.isLanguageFilterOn,
            onCheckedChange = actions.onSetLanguageFilter,
        )
        DimLine(text = stringResource(R.string.connected_languages_kept, preferences.languages.joinToString(", ")))
    }
}

/** The name of this choice in the settings. */
@StringRes
internal fun ConnectedConsent.settingsName(): Int =
    when (this) {
        ConnectedConsent.Off -> R.string.connected_consent_off
        ConnectedConsent.Connected -> R.string.connected_consent_connected
        ConnectedConsent.Learning -> R.string.connected_consent_learning
        ConnectedConsent.Device -> R.string.connected_consent_device
    }

/** The line in the settings saying what this choice does. */
@StringRes
internal fun ConnectedConsent.settingsExplanation(): Int =
    when (this) {
        ConnectedConsent.Off -> R.string.connected_consent_off_body
        ConnectedConsent.Connected -> R.string.connected_consent_connected_body
        ConnectedConsent.Learning -> R.string.connected_consent_learning_body
        ConnectedConsent.Device -> R.string.connected_consent_device_body
    }

/** One choice: a radio button, the name of [consent] and what it does, at least 48dp tall. */
@Composable
private fun ConsentChoice(
    consent: ConnectedConsent,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .selectable(selected = isSelected, role = Role.RadioButton, onClick = onSelect),
        horizontalArrangement = Arrangement.spacedBy(SECTION_GAP),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = isSelected, onClick = null)
        Column {
            Text(
                text = stringResource(consent.settingsName()),
                color = WiredTheme.colors.foreground,
                style = MaterialTheme.typography.labelLarge,
            )
            Text(
                text = stringResource(consent.settingsExplanation()),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/** A dim line about the section. */
@Composable
private fun DimLine(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(text = text, modifier = modifier, color = WiredTheme.colors.dim, style = MaterialTheme.typography.bodyMedium)
}
