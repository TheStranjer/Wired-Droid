package zone.thewired.droid.feature.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/**
 * A button showing the language code of [state], or that it is automatic, that opens a menu of automatic and
 * the [languageChoices]; picking one calls [onSelect], with null for automatic, and closes the menu.
 */
@Composable
internal fun LanguagePicker(
    state: ComposeUiState,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isOpen by remember { mutableStateOf(false) }
    val locales = LocalConfiguration.current.locales
    val deviceLanguages = remember(locales) { List(locales.size()) { locales[it].language } }
    val description =
        stringResource(
            R.string.compose_language_description,
            state.language?.let(::languageName) ?: stringResource(R.string.compose_language_automatic),
        )
    val pick = { code: String? ->
        isOpen = false
        onSelect(code)
    }
    Box(modifier = modifier) {
        BracketButton(
            label = state.language ?: stringResource(R.string.compose_language_auto),
            onClick = { isOpen = true },
            modifier = Modifier.semantics { contentDescription = description },
        )
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            LanguageOption(
                label = stringResource(R.string.compose_language_automatic),
                isChosen = state.language == null,
                onClick = { pick(null) },
            )
            languageChoices(default = state.defaultLanguage, deviceLanguages = deviceLanguages).forEach { code ->
                LanguageOption(
                    label = stringResource(R.string.compose_language_option, languageName(code), code),
                    isChosen = code == state.language,
                    onClick = { pick(code) },
                )
            }
        }
    }
}

/** One line of the language menu, reading [label], in the accent colour when [isChosen]. */
@Composable
private fun LanguageOption(
    label: String,
    isChosen: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = if (isChosen) WiredTheme.colors.accent else WiredTheme.colors.foreground
    DropdownMenuItem(
        text = { Text(text = label, color = color, style = MaterialTheme.typography.labelLarge) },
        onClick = onClick,
        modifier = modifier,
    )
}
