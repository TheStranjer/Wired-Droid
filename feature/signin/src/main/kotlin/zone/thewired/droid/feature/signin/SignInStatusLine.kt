package zone.thewired.droid.feature.signin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.UnsupportedReason
import zone.thewired.droid.core.protocol.session.SessionError

/** Says how checking the address went: nothing when idle, a progress bar while checking, else what went wrong. */
@Composable
internal fun SignInStatusLine(
    status: SignInStatus,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (status == SignInStatus.Checking) {
            StatusText(text = stringResource(R.string.sign_in_checking), color = WiredTheme.colors.dim)
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = WiredTheme.colors.accent,
                trackColor = WiredTheme.colors.borderIdle,
            )
        }
        if (status == SignInStatus.WaitingForBrowser) {
            StatusText(text = stringResource(R.string.sign_in_waiting), color = WiredTheme.colors.dim)
        }
        if (status == SignInStatus.InvalidAddress) {
            StatusText(text = stringResource(R.string.sign_in_invalid), color = WiredTheme.colors.error)
        }
        if (status is SignInStatus.Unsupported) {
            status.reasons.forEach { StatusText(text = reasonText(it), color = WiredTheme.colors.error) }
        }
        if (status is SignInStatus.Failed) {
            StatusText(
                text = stringResource(R.string.sign_in_failed, status.error.describe()),
                color = WiredTheme.colors.error,
            )
        }
    }
}

/** One line of the status, in the monospace face of the app's own messages. */
@Composable
private fun StatusText(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Text(text = text, modifier = modifier, color = color, style = MaterialTheme.typography.labelLarge)
}

/** The sentence for [reason]. */
@Composable
@ReadOnlyComposable
private fun reasonText(reason: UnsupportedReason): String =
    when {
        reason is UnsupportedReason.UnknownSoftware -> {
            stringResource(R.string.sign_in_unknown_software, reason.software.name)
        }

        reason is UnsupportedReason.SoftwareTooOld -> {
            stringResource(
                R.string.sign_in_too_old,
                reason.software.name,
                reason.software.version,
                reason.minimumVersion,
            )
        }

        else -> {
            stringResource(R.string.sign_in_unreachable)
        }
    }

/** What to tell the person about this failure: the network's detail, the server's message, else the kind of error. */
private fun SessionError.describe(): String =
    when {
        this is SessionError.Network -> detail
        this is SessionError.Server -> message.ifBlank { status.toString() }
        else -> this::class.simpleName.orEmpty()
    }
