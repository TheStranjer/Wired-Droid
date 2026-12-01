package zone.thewired.droid.feature.signin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.theme.WiredFonts
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/**
 * The sign-in screen: a field for the server's address, a connect button and a line saying how
 * checking the address went. It only reports what the person did; [SignInRoute] connects it to the view model.
 */
@Composable
public fun SignInScreen(
    state: SignInUiState,
    onAddressChange: (String) -> Unit,
    onConnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isConnectEnabled = state.status != SignInStatus.Checking && state.address.isNotBlank()
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(WiredTheme.colors.background)
                .safeDrawingPadding()
                .imePadding()
                .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PromptHeader(title = stringResource(R.string.sign_in_header))
        AddressField(
            address = state.address,
            isInvalid = state.status == SignInStatus.InvalidAddress,
            onAddressChange = onAddressChange,
            onGo = { if (isConnectEnabled) onConnect() },
        )
        BracketButton(
            label = stringResource(R.string.sign_in_connect),
            onClick = onConnect,
            enabled = isConnectEnabled,
        )
        SignInStatusLine(status = state.status)
        Text(
            text = stringResource(R.string.sign_in_new_here),
            color = WiredTheme.colors.dim,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** The field the server's address is typed in, in the monospace face; the keyboard's Go key calls [onGo]. */
@Composable
private fun AddressField(
    address: String,
    isInvalid: Boolean,
    onAddressChange: (String) -> Unit,
    onGo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = address,
        onValueChange = onAddressChange,
        modifier = modifier.fillMaxWidth(),
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = WiredFonts.mono),
        label = { Text(text = stringResource(R.string.sign_in_address_label)) },
        placeholder = { Text(text = stringResource(R.string.sign_in_address_hint)) },
        supportingText = { Text(text = stringResource(R.string.sign_in_address_help)) },
        isError = isInvalid,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
        keyboardActions = KeyboardActions(onGo = { onGo() }),
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedTextColor = WiredTheme.colors.foreground,
                unfocusedTextColor = WiredTheme.colors.foreground,
                focusedBorderColor = WiredTheme.colors.borderFocus,
                unfocusedBorderColor = WiredTheme.colors.borderIdle,
                errorBorderColor = WiredTheme.colors.error,
                focusedLabelColor = WiredTheme.colors.accent,
                unfocusedLabelColor = WiredTheme.colors.dim,
                errorLabelColor = WiredTheme.colors.error,
                focusedPlaceholderColor = WiredTheme.colors.dim,
                unfocusedPlaceholderColor = WiredTheme.colors.dim,
                focusedSupportingTextColor = WiredTheme.colors.dim,
                unfocusedSupportingTextColor = WiredTheme.colors.dim,
                errorSupportingTextColor = WiredTheme.colors.error,
                cursorColor = WiredTheme.colors.accent,
            ),
    )
}
