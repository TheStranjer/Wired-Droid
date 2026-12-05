package zone.thewired.droid.feature.settings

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.session.PostingDefaults

/** The visibilities offered as a default, widest first. */
private val CHOICES =
    listOf(Visibility.Public, Visibility.Unlisted, Visibility.FollowersOnly, Visibility.Direct)

/** The space between the parts of the section. */
private val SECTION_SPACING = 8.dp

/** The active account's posting defaults from [state]: its visibility choices and the sensitive-media switch. */
@Composable
internal fun PostingDefaultsSection(
    state: AccountsUiState,
    actions: AccountsActions,
    modifier: Modifier = Modifier,
) {
    val active = state.accounts.firstOrNull { it.key == state.activeKey } ?: return
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(SECTION_SPACING)) {
        PromptHeader(title = stringResource(R.string.accounts_defaults_title, active.handle.toString()))
        val defaults = state.postingDefaults
        when {
            state.isLoadingDefaults -> DefaultsNote(text = stringResource(R.string.accounts_defaults_loading))
            defaults == null -> DefaultsNote(text = stringResource(R.string.accounts_defaults_unknown))
            else -> DefaultsChoices(defaults = defaults, actions = actions)
        }
        if (state.hasDefaultsSaveFailed) {
            DefaultsNote(text = stringResource(R.string.accounts_defaults_failed), color = WiredTheme.colors.error)
        }
    }
}

/** The name of this visibility as a default for new posts. */
@StringRes
internal fun Visibility.choiceLabel(): Int =
    when (this) {
        Visibility.Public -> R.string.accounts_visibility_public
        Visibility.Unlisted -> R.string.accounts_visibility_unlisted
        Visibility.FollowersOnly -> R.string.accounts_visibility_followers
        Visibility.Direct -> R.string.accounts_visibility_direct
        Visibility.LocalOnly -> R.string.accounts_visibility_local
    }

/** One line about the defaults, in [color]. */
@Composable
private fun DefaultsNote(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = WiredTheme.colors.dim,
) {
    Text(text = text, modifier = modifier, color = color, style = MaterialTheme.typography.bodyMedium)
}

/** The loaded [defaults]: one row per visibility, then the sensitive-media switch. */
@Composable
private fun DefaultsChoices(
    defaults: PostingDefaults,
    actions: AccountsActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(SECTION_SPACING)) {
        Text(
            text = stringResource(R.string.accounts_defaults_visibility),
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.labelLarge,
        )
        CHOICES.forEach { visibility ->
            VisibilityChoice(
                visibility = visibility,
                isSelected = visibility == defaults.visibility,
                onSelect = { actions.onSetVisibility(visibility) },
            )
        }
        SwitchRow(
            label = stringResource(R.string.accounts_defaults_sensitive),
            isChecked = defaults.isSensitive,
            onCheckedChange = actions.onSetSensitive,
        )
    }
}

/** One choice: a radio button and the name of [visibility], at least 48dp tall. */
@Composable
private fun VisibilityChoice(
    visibility: Visibility,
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
        horizontalArrangement = Arrangement.spacedBy(SECTION_SPACING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = isSelected, onClick = null)
        Text(
            text = stringResource(visibility.choiceLabel()),
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}
