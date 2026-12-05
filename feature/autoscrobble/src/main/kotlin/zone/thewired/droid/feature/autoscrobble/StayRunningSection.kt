package zone.thewired.droid.feature.autoscrobble

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader

/** Keeping the system from stopping the app: battery optimization, MIUI's autostart and keep listening. */
@Composable
internal fun StayRunningSection(
    state: AutoScrobbleSettingsUiState,
    actions: AutoScrobbleSettingsActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(PART_GAP)) {
        PromptHeader(title = stringResource(R.string.autoscrobble_stay_header))
        BodyText(text = stringResource(R.string.autoscrobble_stay_body))
        val battery =
            if (state.isBatteryExempt) {
                R.string.autoscrobble_battery_exempt
            } else {
                R.string.autoscrobble_battery_optimized
            }
        BodyText(text = stringResource(battery))
        BracketButton(
            label = stringResource(R.string.autoscrobble_battery_open),
            onClick = actions.onOpenBatterySettings,
        )
        if (state.hasAutostartPage) {
            BodyText(text = stringResource(R.string.autoscrobble_autostart_body))
            BracketButton(
                label = stringResource(R.string.autoscrobble_autostart_open),
                onClick = actions.onOpenAutostart,
            )
            BracketButton(label = stringResource(R.string.autoscrobble_app_info), onClick = actions.onOpenAppInfo)
        }
        SettingSwitch(
            label = stringResource(R.string.autoscrobble_keep_switch),
            isChecked = state.isKeptListening,
            onCheckedChange = actions.onSetKeptListening,
        )
        BodyText(text = stringResource(R.string.autoscrobble_keep_body))
    }
}
