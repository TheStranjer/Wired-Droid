package zone.thewired.droid.feature.autoscrobble

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Visibility

/** The space between the screen's parts. */
private val PART_GAP = 8.dp

/** Who a listen can be shown to; servers refuse local-only listens. */
private val OFFERED_VISIBILITIES =
    listOf(Visibility.Public, Visibility.Unlisted, Visibility.FollowersOnly, Visibility.Direct)

/**
 * The auto-scrobble settings: the on/off switch, which apps each account takes listens from while on,
 * notification access and how to grant it, each app's mode, what happens when two apps play and who sees listens.
 * It only shows [state] and reports to [actions]; [AutoScrobbleSettingsRoute] connects it to the view model.
 */
@Composable
internal fun AutoScrobbleSettingsScreen(
    state: AutoScrobbleSettingsUiState,
    actions: AutoScrobbleSettingsActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(WiredTheme.colors.background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(PART_GAP),
    ) {
        PromptHeader(title = stringResource(R.string.autoscrobble_settings_header))
        BodyText(text = stringResource(R.string.autoscrobble_settings_body))
        SettingSwitch(
            label = stringResource(R.string.autoscrobble_settings_header),
            isChecked = state.isEnabled,
            onCheckedChange = actions.onSetEnabled,
        )
        if (state.isEnabled) {
            AccountsSection(state = state, actions = actions)
        }
        AccessSection(hasAccess = state.hasAccess, actions = actions)
        PlayersSection(state = state, actions = actions)
        PromptHeader(title = stringResource(R.string.autoscrobble_priority_header))
        SettingSwitch(
            label = stringResource(R.string.autoscrobble_priority_switch),
            isChecked = state.isPriorityBypassed,
            onCheckedChange = actions.onSetBypassed,
        )
        VisibilitySection(selected = state.visibility, onSelectVisibility = actions.onSelectVisibility)
    }
}

/** Whether notification access is on and, while it is off, how to grant it. */
@Composable
private fun AccessSection(
    hasAccess: Boolean,
    actions: AutoScrobbleSettingsActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(PART_GAP)) {
        PromptHeader(title = stringResource(R.string.autoscrobble_access_header))
        if (hasAccess) {
            BodyText(text = stringResource(R.string.autoscrobble_access_on))
        } else {
            BodyText(text = stringResource(R.string.autoscrobble_access_off))
            BracketButton(label = stringResource(R.string.autoscrobble_access_open), onClick = actions.onOpenAccess)
            BodyText(text = stringResource(R.string.autoscrobble_access_restricted))
            BracketButton(label = stringResource(R.string.autoscrobble_app_info), onClick = actions.onOpenAppInfo)
        }
    }
}

/** The choice of who sees listens, one row per visibility. */
@Composable
private fun VisibilitySection(
    selected: Visibility,
    onSelectVisibility: (Visibility) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        PromptHeader(title = stringResource(R.string.autoscrobble_visibility_header))
        OFFERED_VISIBILITIES.forEach { visibility ->
            VisibilityRow(
                visibility = visibility,
                isSelected = visibility == selected,
                onSelect = { onSelectVisibility(visibility) },
            )
        }
    }
}

/** A paragraph of [text] in the body face. */
@Composable
internal fun BodyText(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier,
        color = WiredTheme.colors.foreground,
        style = MaterialTheme.typography.bodyMedium,
    )
}
