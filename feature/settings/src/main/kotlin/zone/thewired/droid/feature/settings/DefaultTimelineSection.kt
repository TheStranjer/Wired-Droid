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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.data.timeline.DefaultTimeline
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** The space between the parts of the section. */
private val SECTION_SPACING = 8.dp

/** The timeline the active account in [state] opens on, one row per choice; nothing without choices. */
@Composable
internal fun DefaultTimelineSection(
    state: AccountsUiState,
    actions: AccountsActions,
    modifier: Modifier = Modifier,
) {
    if (state.timelineChoices.isEmpty()) return
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(SECTION_SPACING)) {
        PromptHeader(title = stringResource(R.string.accounts_opens_on_title))
        state.timelineChoices.forEach { choice ->
            TimelineChoice(
                choice = choice,
                isSelected = choice == state.defaultTimeline,
                onSelect = { actions.onSetDefaultTimeline(choice) },
            )
        }
    }
}

/** The name of this timeline as the one to open on. */
@StringRes
internal fun DefaultTimeline.choiceLabel(): Int =
    when (this) {
        DefaultTimeline.Home -> R.string.accounts_opens_on_home
        DefaultTimeline.Local -> R.string.accounts_opens_on_local
        DefaultTimeline.Federated -> R.string.accounts_opens_on_federated
        DefaultTimeline.Connected -> R.string.accounts_opens_on_connected
        DefaultTimeline.Trending -> R.string.accounts_opens_on_trending
    }

/** One choice: a radio button and the name of [choice], at least 48dp tall. */
@Composable
private fun TimelineChoice(
    choice: DefaultTimeline,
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
            text = stringResource(choice.choiceLabel()),
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}
