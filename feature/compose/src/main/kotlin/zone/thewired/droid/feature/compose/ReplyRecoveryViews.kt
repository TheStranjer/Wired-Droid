package zone.thewired.droid.feature.compose

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.ErrorBanner
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.component.WiredAlertDialog
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.ui.post.label

/** The failure to load the post being answered, [error], with `[retry]` and `[continue]`. */
@Composable
internal fun ReplyFailureBanner(
    error: SessionError,
    actions: ReplyRecoveryActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        ErrorBanner(
            message = stringResource(R.string.compose_reply_failed, error.label()),
            onRetry = actions.onRetry,
        )
        BracketButton(label = stringResource(R.string.compose_reply_continue), onClick = actions.onContinue)
    }
}

/** The line that says the reply's target could not be checked. */
@Composable
internal fun ReplyUncheckedNote(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.compose_reply_unchecked),
        modifier = modifier,
        color = WiredTheme.colors.error,
        style = MaterialTheme.typography.bodyMedium,
    )
}

/** The dialog that asks who may see an unchecked reply. */
@Composable
internal fun ReplyVisibilityDialog(
    actions: ReplyRecoveryActions,
    modifier: Modifier = Modifier,
) {
    WiredAlertDialog(
        // Tapping outside or going back keeps the reply followers only.
        onDismissRequest = actions.onKeepFollowersOnly,
        // The choices are all in the body, one per line.
        confirmButton = {},
        modifier = modifier,
        title = { PromptHeader(title = stringResource(R.string.compose_reply_dialog_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = stringResource(R.string.compose_reply_dialog_body),
                    color = WiredTheme.colors.foreground,
                    style = MaterialTheme.typography.bodyMedium,
                )
                BracketButton(
                    label = stringResource(R.string.compose_reply_keep_followers),
                    onClick = actions.onKeepFollowersOnly,
                )
                BracketButton(
                    label = stringResource(R.string.compose_reply_make_public),
                    onClick = actions.onMakePublic,
                )
                BracketButton(label = stringResource(R.string.compose_retry), onClick = actions.onRetry)
                BracketButton(label = stringResource(R.string.compose_reply_discard), onClick = actions.onDiscard)
            }
        },
    )
}
