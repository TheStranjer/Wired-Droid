package zone.thewired.droid.feature.admin.users

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.component.RelativeTime
import zone.thewired.droid.core.designsystem.component.WiredAlertDialog
import zone.thewired.droid.core.designsystem.overlay.OverlayPresence
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminPolicy
import zone.thewired.droid.core.protocol.admin.AdminUser
import zone.thewired.droid.core.protocol.admin.AdminUserAction
import zone.thewired.droid.core.protocol.admin.AdminUserDetail
import zone.thewired.droid.core.ui.account.AccountRow
import zone.thewired.droid.feature.admin.R
import kotlin.time.Instant

/** The space between the parts of a section. */
private val SECTION_SPACING = 8.dp

/**
 * Who [user] is: the account, its badges, its admin name, email, age at [now] and why it signed up. Tapping the
 * account calls [onOpenProfile] with its id, or does nothing when that is null.
 */
@Composable
internal fun UserAbout(
    user: AdminUser,
    now: Instant,
    onOpenProfile: ((String) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(SECTION_SPACING)) {
        AccountRow(account = user.author, onClick = { onOpenProfile?.invoke(user.id) })
        Row(horizontalArrangement = Arrangement.spacedBy(SECTION_SPACING)) {
            badges(user).forEach { badge ->
                Text(
                    text = stringResource(badge),
                    color = WiredTheme.colors.dim,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        PromptHeader(title = stringResource(R.string.admin_user_about))
        UserFact(text = stringResource(R.string.admin_user_nickname, user.nickname))
        user.email?.let { email ->
            UserFact(text = stringResource(R.string.admin_user_email, email))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(SECTION_SPACING)) {
            UserFact(text = stringResource(R.string.admin_user_joined))
            RelativeTime(then = user.createdAt, now = now)
        }
        user.registrationReason?.takeIf { it.isNotBlank() }?.let { reason ->
            UserFact(text = stringResource(R.string.admin_user_reason, reason))
        }
    }
}

/** One line about an account, as plain text. */
@Composable
private fun UserFact(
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

/**
 * A button for each action [detail] offers that calls [onPerform], disabled while [isBusy]. The heavy ones ask
 * first, naming the account by its handle.
 */
@Composable
internal fun UserActionButtons(
    detail: AdminUserDetail,
    isBusy: Boolean,
    onPerform: (AdminUserAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirming by rememberSaveable { mutableStateOf<AdminUserAction?>(null) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(SECTION_SPACING)) {
        PromptHeader(title = stringResource(R.string.admin_user_actions))
        if (detail.actions.isEmpty()) {
            Text(
                text = stringResource(R.string.admin_user_no_actions),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            FlowRow {
                detail.actions.forEach { action ->
                    BracketButton(
                        label = stringResource(ACTION_LABELS.getValue(action)),
                        onClick = { if (action in CONFIRMED_ACTIONS) confirming = action else onPerform(action) },
                        enabled = !isBusy,
                    )
                }
            }
        }
        confirming?.let { action ->
            ActionConfirmDialog(
                label = stringResource(ACTION_LABELS.getValue(action)),
                handle =
                    detail.user.author.handle
                        .toString(),
                onConfirm = {
                    onPerform(action)
                    confirming = null
                },
                onDismiss = { confirming = null },
            )
        }
    }
}

/**
 * Asks before the action called [label] is done to the account [handle]: confirming runs [onConfirm];
 * cancelling or going back runs [onDismiss].
 */
@Composable
private fun ActionConfirmDialog(
    label: String,
    handle: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OverlayPresence()
    WiredAlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            BracketButton(label = stringResource(R.string.admin_user_confirm), onClick = onConfirm)
        },
        modifier = modifier,
        dismissButton = {
            BracketButton(label = stringResource(R.string.admin_report_cancel), onClick = onDismiss)
        },
        title = { PromptHeader(title = label) },
        text = {
            Text(
                text = stringResource(R.string.admin_user_confirm_body, handle),
                color = WiredTheme.colors.foreground,
                style = MaterialTheme.typography.bodyMedium,
            )
        },
    )
}

/**
 * A button for each policy [detail] offers, lit while it is on for the account, that calls [onTogglePolicy];
 * disabled while [isBusy].
 */
@Composable
internal fun UserPolicies(
    detail: AdminUserDetail,
    isBusy: Boolean,
    onTogglePolicy: (AdminPolicy) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(SECTION_SPACING)) {
        PromptHeader(title = stringResource(R.string.admin_user_policies))
        FlowRow {
            detail.policies.forEach { policy ->
                BracketButton(
                    label = stringResource(POLICY_LABELS.getValue(policy)),
                    onClick = { onTogglePolicy(policy) },
                    isActive = policy in detail.user.policies,
                    enabled = !isBusy,
                )
            }
        }
    }
}
