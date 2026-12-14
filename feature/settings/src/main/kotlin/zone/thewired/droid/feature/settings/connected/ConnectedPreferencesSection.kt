package zone.thewired.droid.feature.settings.connected

import android.os.LocaleList
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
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
        LanguageFilter(preferences = preferences, actions = actions)
    }
}

/**
 * The language filter of [preferences]: its switch, the languages it keeps, and the picker that changes them;
 * changes go to [actions].
 */
@Composable
private fun LanguageFilter(
    preferences: ConnectedPreferences,
    actions: ConnectedWeightsActions,
    modifier: Modifier = Modifier,
) {
    var isPicking by rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SECTION_GAP)) {
        PromptHeader(title = stringResource(R.string.connected_languages_title))
        SwitchRow(
            label = stringResource(R.string.connected_language_filter),
            isChecked = preferences.isLanguageFilterOn,
            onCheckedChange = actions.onSetLanguageFilter,
        )
        KeptLanguages(kept = preferences.languages.joinToString(", "), onChange = { isPicking = true })
        if (isPicking) {
            ConnectedLanguagesDialog(
                kept = LanguageCodes(preferences.languages),
                deviceLanguages = LocalConfiguration.current.locales.toLanguageCodes(),
                onSave = { codes ->
                    actions.onSetLanguages(codes)
                    isPicking = false
                },
                onDismiss = { isPicking = false },
            )
        }
    }
}

/** The line naming the [kept] languages; tapping it or the button beside it calls [onChange]. */
@Composable
private fun KeptLanguages(
    kept: String,
    onChange: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val changeLabel = stringResource(R.string.connected_languages_change)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(onClickLabel = changeLabel, role = Role.Button, onClick = onChange),
        horizontalArrangement = Arrangement.spacedBy(SECTION_GAP),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DimLine(
            text = stringResource(R.string.connected_languages_kept, kept),
            modifier = Modifier.weight(1f),
        )
        BracketButton(label = changeLabel, onClick = onChange)
    }
}

/** The language codes of these locales, in the reader's order of preference. */
private fun LocaleList.toLanguageCodes(): LanguageCodes = LanguageCodes(List(size()) { get(it).language })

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
