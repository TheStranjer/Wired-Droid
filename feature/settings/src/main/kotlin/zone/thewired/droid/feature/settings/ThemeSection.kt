package zone.thewired.droid.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** The theme picker: one selectable row per theme, each drawn in its own colours. */
@Composable
internal fun ThemeSection(
    selected: ThemeName,
    onSelectTheme: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        PromptHeader(title = stringResource(R.string.settings_theme))
        ThemeName.entries.forEach { theme ->
            ThemeRow(
                theme = theme,
                isSelected = theme == selected,
                onSelect = { onSelectTheme(theme.settingsId()) },
            )
        }
    }
}

/** One row of the picker: a radio button and a swatch of [theme], at least 48dp tall. */
@Composable
private fun ThemeRow(
    theme: ThemeName,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .selectable(selected = isSelected, role = Role.RadioButton, onClick = onSelect)
                .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = isSelected, onClick = null)
        ThemeSwatch(theme = theme, modifier = Modifier.weight(1f))
    }
}

/** A sample prompt header and a line of body text, drawn in the colours of [theme]. */
@Composable
private fun ThemeSwatch(
    theme: ThemeName,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        WiredTheme(theme) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .background(WiredTheme.colors.background)
                        .border(width = 1.dp, color = WiredTheme.colors.borderIdle)
                        .padding(8.dp),
            ) {
                PromptHeader(title = stringResource(theme.labelRes()))
                Text(
                    text = stringResource(R.string.settings_theme_sample),
                    color = WiredTheme.colors.foreground,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

/** The id the settings store keeps for this theme: its lowercase name. */
internal fun ThemeName.settingsId(): String = name.lowercase()

/** The theme whose id is [id]; the default theme for an id nobody knows. */
internal fun themeWithId(id: String): ThemeName =
    ThemeName.entries.firstOrNull { it.settingsId() == id } ?: ThemeName.Wired

/** The string resource that names this theme. */
@StringRes
private fun ThemeName.labelRes(): Int =
    when (this) {
        ThemeName.Wired -> R.string.settings_theme_wired
        ThemeName.Lain -> R.string.settings_theme_lain
        ThemeName.Bnet -> R.string.settings_theme_bnet
    }
