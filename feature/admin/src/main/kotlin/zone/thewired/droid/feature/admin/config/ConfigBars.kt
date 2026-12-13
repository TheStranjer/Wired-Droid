package zone.thewired.droid.feature.admin.config

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.component.WiredAlertDialog
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.feature.admin.R

/** The room at the sides of a bar. */
private val BAR_PADDING = 16.dp

/** Says that changes wait for a restart, and restarts the server once the admin has confirmed it. */
@Composable
internal fun RebootBanner(
    isBusy: Boolean,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isAsking by rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier.background(WiredTheme.colors.barBackground)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = BAR_PADDING),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.admin_config_reboot),
                modifier = Modifier.weight(1f),
                color = WiredTheme.colors.warn,
                style = MaterialTheme.typography.bodyMedium,
            )
            BracketButton(
                label = stringResource(R.string.admin_config_restart),
                onClick = { isAsking = true },
                enabled = !isBusy,
            )
        }
        if (isAsking) {
            RestartQuestion(onDismiss = { isAsking = false }, onRestart = onRestart)
        }
    }
}

/** Asks whether to restart the server; [onDismiss] closes the question, whichever the answer. */
@Composable
private fun RestartQuestion(
    onDismiss: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WiredAlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            BracketButton(
                label = stringResource(R.string.admin_config_restart),
                onClick = {
                    onDismiss()
                    onRestart()
                },
            )
        },
        modifier = modifier,
        dismissButton = {
            BracketButton(label = stringResource(R.string.admin_report_cancel), onClick = onDismiss)
        },
        title = { PromptHeader(title = stringResource(R.string.admin_config_restart_title)) },
        text = { Text(text = stringResource(R.string.admin_config_restart_body)) },
    )
}

/** How many changes are unsaved, with the buttons that drop or store them. */
@Composable
internal fun PendingBar(
    count: Int,
    isBusy: Boolean,
    actions: ConfigActions,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .background(WiredTheme.colors.barBackground)
                .padding(horizontal = BAR_PADDING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = pluralStringResource(R.plurals.admin_config_pending, count, count),
            color = WiredTheme.colors.barForeground,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(modifier = Modifier.weight(1f))
        BracketButton(
            label = stringResource(R.string.admin_config_discard),
            onClick = actions.onDiscard,
            enabled = !isBusy,
        )
        BracketButton(
            label = stringResource(R.string.admin_config_apply),
            onClick = actions.onApply,
            enabled = !isBusy,
        )
    }
}
