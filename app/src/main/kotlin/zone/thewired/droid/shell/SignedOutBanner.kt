package zone.thewired.droid.shell

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.R
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.designsystem.component.ErrorBanner

/** Says that [account] was signed out by its server, with a button that signs it in again. */
@Composable
internal fun SignedOutBanner(
    account: StoredAccount,
    onSignInAgain: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ErrorBanner(
        message = stringResource(R.string.signed_out_banner, account.handle.toString()),
        modifier = modifier,
        onRetry = onSignInAgain,
        retryLabel = stringResource(R.string.sign_in_again),
    )
}
