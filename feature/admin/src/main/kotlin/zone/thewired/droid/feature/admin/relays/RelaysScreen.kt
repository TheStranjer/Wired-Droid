package zone.thewired.droid.feature.admin.relays

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.ErrorBanner
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.ui.post.label
import zone.thewired.droid.feature.admin.R

/** The space around the empty message. */
private val SCREEN_PADDING = 12.dp

/** The space at the sides of the field's row. */
private val FIELD_SIDE_PADDING = 16.dp

/** The relays the server follows, a field to follow another, and unfollow buttons that ask first. */
@Composable
public fun RelaysScreen(
    account: String?,
    state: RelaysUiState,
    address: TextFieldState,
    actions: RelaysActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(WiredTheme.colors.background).safeDrawingPadding()) {
        ScreenHeader(
            title = stringResource(R.string.admin_section_relays),
            onBack = actions.onBack,
            account = account,
        )
        state.error?.let { error ->
            ErrorBanner(
                message = error.label(),
                onDismiss = actions.onDismissError,
                onRetry = actions.onRetry.takeIf { state.relays.isEmpty() },
                retryLabel = stringResource(R.string.admin_report_retry),
            )
        }
        FollowField(address = address, isBusy = state.isBusy, onFollow = actions.onFollow)
        if (!state.isLoading && state.relays.isEmpty()) {
            Text(
                text = stringResource(R.string.admin_relays_empty),
                modifier = Modifier.padding(SCREEN_PADDING),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(items = state.relays, key = { it.actor }) { relay ->
                RelayRow(
                    relay = relay,
                    isBusy = state.isBusy,
                    onUnfollow = { isForced -> actions.onUnfollow(relay, isForced) },
                )
            }
        }
    }
}

/** The field for a relay's [address] and the button that follows it; the button waits while [isBusy]. */
@Composable
private fun FollowField(
    address: TextFieldState,
    isBusy: Boolean,
    onFollow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = FIELD_SIDE_PADDING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            state = address,
            modifier = Modifier.weight(1f),
            label = { Text(stringResource(R.string.admin_relay_address)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
            onKeyboardAction = { onFollow() },
            lineLimits = TextFieldLineLimits.SingleLine,
        )
        BracketButton(
            label = stringResource(R.string.admin_relay_follow),
            onClick = onFollow,
            enabled = !isBusy && address.text.isNotBlank(),
        )
    }
}
