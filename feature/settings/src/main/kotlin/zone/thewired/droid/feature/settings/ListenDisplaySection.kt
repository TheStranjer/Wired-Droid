package zone.thewired.droid.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.datastore.AppSettings
import zone.thewired.droid.core.datastore.ListenAgeUnit
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** The fewest units the listen age can be set to. */
internal const val MIN_LISTEN_MAX_AGE = 1

/** The most units the listen age can be set to. */
internal const val MAX_LISTEN_MAX_AGE = 99

/**
 * Whether listens show on posts ([AppSettings.areListensShown]), whether listen history names the app each
 * was played in ([AppSettings.isListenSourceShown]) and, while listens show, how old they may be:
 * `[less] 2 [more]` and one bracket button per unit, the chosen one marked. Changes go to [onShowChange],
 * [onSourceShownChange] and [onSetMaxAge].
 */
@Composable
internal fun ListenDisplaySection(
    settings: AppSettings,
    onShowChange: (Boolean) -> Unit,
    onSetMaxAge: (Int, ListenAgeUnit) -> Unit,
    onSourceShownChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SwitchRow(
            label = stringResource(R.string.settings_listens_shown),
            isChecked = settings.areListensShown,
            onCheckedChange = onShowChange,
        )
        SwitchRow(
            label = stringResource(R.string.settings_listen_source_shown),
            isChecked = settings.isListenSourceShown,
            onCheckedChange = onSourceShownChange,
        )
        if (settings.areListensShown) {
            Text(
                text = stringResource(R.string.settings_listen_age),
                color = WiredTheme.colors.foreground,
                style = MaterialTheme.typography.labelLarge,
            )
            AmountRow(amount = settings.listenMaxAgeAmount, unit = settings.listenMaxAgeUnit, onSetMaxAge = onSetMaxAge)
            UnitRow(amount = settings.listenMaxAgeAmount, unit = settings.listenMaxAgeUnit, onSetMaxAge = onSetMaxAge)
        }
    }
}

/** `[less] 2 [more]`: [amount] with a button to step it each way, disabled at its end of the range. */
@Composable
private fun AmountRow(
    amount: Int,
    unit: ListenAgeUnit,
    onSetMaxAge: (Int, ListenAgeUnit) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        BracketButton(
            label = stringResource(R.string.settings_listen_age_less),
            onClick = { onSetMaxAge(amount - 1, unit) },
            enabled = amount > MIN_LISTEN_MAX_AGE,
        )
        Text(
            text = amount.toString(),
            color = WiredTheme.colors.accent,
            style = MaterialTheme.typography.labelLarge,
        )
        BracketButton(
            label = stringResource(R.string.settings_listen_age_more),
            onClick = { onSetMaxAge(amount + 1, unit) },
            enabled = amount < MAX_LISTEN_MAX_AGE,
        )
    }
}

/** One button per unit, [unit] marked; tapping one keeps [amount]. */
@Composable
private fun UnitRow(
    amount: Int,
    unit: ListenAgeUnit,
    onSetMaxAge: (Int, ListenAgeUnit) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier) {
        ListenAgeUnit.entries.forEach { entry ->
            BracketButton(
                label = unitLabel(entry),
                onClick = { onSetMaxAge(amount, entry) },
                isActive = entry == unit,
            )
        }
    }
}

/** The name of [unit] as its button shows it. */
@Composable
@ReadOnlyComposable
private fun unitLabel(unit: ListenAgeUnit): String =
    stringResource(
        when (unit) {
            ListenAgeUnit.Minutes -> R.string.settings_listen_age_minutes
            ListenAgeUnit.Hours -> R.string.settings_listen_age_hours
            ListenAgeUnit.Days -> R.string.settings_listen_age_days
        },
    )
