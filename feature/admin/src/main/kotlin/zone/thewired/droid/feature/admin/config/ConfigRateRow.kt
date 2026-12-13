package zone.thewired.droid.feature.admin.config

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.feature.admin.R

/** The least height of a row that flips a switch. */
private val RATE_SWITCH_HEIGHT = 48.dp

/** The limit a rate starts from when it is first turned on. */
private val NEW_LIMIT = RateLimit(windowMillis = 1_000, requests = 10)

/** A setting that is a rate limit: off, one limit for everyone, or one each for the signed out and signed in. */
@Composable
internal fun ConfigRateRow(
    model: ConfigRowModel,
    onChange: (ConfigValue) -> Unit,
    modifier: Modifier = Modifier,
    onReset: (() -> Unit)? = null,
) {
    ConfigEditorFrame(
        model = model,
        shown = model.value.rateOrNull(),
        modifier = modifier,
        onReset = onReset,
    ) { rate ->
        RateSwitch(
            label = R.string.admin_config_rate_limited,
            isOn = rate.everyone != null,
            isEnabled = model.isEnabled,
            onToggle = { isOn -> onChange(ConfigRate(everyone = NEW_LIMIT.takeIf { isOn }).toValue()) },
        )
        rate.everyone?.let { everyone ->
            LimitedRate(
                everyone = everyone,
                signedIn = rate.signedIn,
                isEnabled = model.isEnabled,
                onRateChange = { onChange(it.toValue()) },
            )
        }
    }
}

/** The fields of a rate that is limited, with the switch that splits it. */
@Composable
private fun LimitedRate(
    everyone: RateLimit,
    signedIn: RateLimit?,
    isEnabled: Boolean,
    onRateChange: (ConfigRate) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        if (signedIn != null) RateHeading(text = R.string.admin_config_rate_signed_out)
        RateFields(
            limit = everyone,
            isEnabled = isEnabled,
            onChange = { onRateChange(ConfigRate(everyone = it, signedIn = signedIn)) },
        )
        RateSwitch(
            label = R.string.admin_config_rate_split,
            isOn = signedIn != null,
            isEnabled = isEnabled,
            onToggle = { isOn ->
                onRateChange(ConfigRate(everyone = everyone, signedIn = everyone.takeIf { isOn }))
            },
        )
        if (signedIn != null) {
            RateHeading(text = R.string.admin_config_rate_signed_in)
            RateFields(
                limit = signedIn,
                isEnabled = isEnabled,
                onChange = { onRateChange(ConfigRate(everyone = everyone, signedIn = it)) },
            )
        }
    }
}

/** A switch named [label] whose whole row toggles it. */
@Composable
private fun RateSwitch(
    @StringRes label: Int,
    isOn: Boolean,
    isEnabled: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = RATE_SWITCH_HEIGHT)
                .toggleable(value = isOn, enabled = isEnabled, role = Role.Switch, onValueChange = onToggle),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(label),
            modifier = Modifier.weight(weight = 1f),
            style = MaterialTheme.typography.labelLarge,
        )
        Switch(checked = isOn, onCheckedChange = null, enabled = isEnabled)
    }
}

/** Names whose limit the fields under it set. */
@Composable
private fun RateHeading(
    @StringRes text: Int,
    modifier: Modifier = Modifier,
) {
    Text(
        text = stringResource(text),
        modifier = modifier.semantics { heading() },
        color = WiredTheme.colors.dim,
        style = MaterialTheme.typography.labelMedium,
    )
}

/** The two numbers of [limit]: how many requests, and every how many milliseconds. */
@Composable
private fun RateFields(
    limit: RateLimit,
    isEnabled: Boolean,
    onChange: (RateLimit) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        ConfigNumberField(
            text = limit.requests.toString(),
            isDecimal = false,
            isEnabled = isEnabled,
            onChange = { value -> value.wholeOrNull()?.let { onChange(limit.copy(requests = it)) } },
            label = stringResource(R.string.admin_config_rate_requests),
        )
        ConfigNumberField(
            text = limit.windowMillis.toString(),
            isDecimal = false,
            isEnabled = isEnabled,
            onChange = { value -> value.wholeOrNull()?.let { onChange(limit.copy(windowMillis = it)) } },
            label = stringResource(R.string.admin_config_rate_window),
        )
    }
}
