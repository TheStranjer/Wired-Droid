package zone.thewired.droid.feature.admin.users

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.ErrorBanner
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminUserDetail
import zone.thewired.droid.core.ui.post.label
import zone.thewired.droid.feature.admin.R
import kotlin.time.Instant

/** The space around the screen's content. */
private val SCREEN_PADDING = 16.dp

/** The space between the parts of the screen. */
private val SPACING = 8.dp

/**
 * An account as [state] holds it: who it is, its state, its actions (heavy ones ask first) and its policies,
 * each lit while on. While busy every button is disabled; once the account is gone it says so. [now] dates it.
 */
@Composable
public fun UserScreen(
    state: UserUiState,
    account: String?,
    now: Instant,
    actions: UserActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(WiredTheme.colors.background)
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(SCREEN_PADDING),
        verticalArrangement = Arrangement.spacedBy(SPACING),
    ) {
        ScreenHeader(
            title = stringResource(R.string.admin_user_title),
            onBack = actions.onBack,
            account = account,
        )
        state.error?.let { error ->
            ErrorBanner(
                message = error.label(),
                onRetry = actions.onRetry.takeIf { state.detail == null },
                onDismiss = actions.onDismissError,
                retryLabel = stringResource(R.string.admin_report_retry),
            )
        }
        val detail = state.detail
        if (state.isGone) {
            Text(
                text = stringResource(R.string.admin_user_gone),
                color = WiredTheme.colors.foreground,
                style = MaterialTheme.typography.bodyMedium,
            )
        } else if (detail != null) {
            UserBody(detail = detail, isBusy = state.isBusy, now = now, actions = actions)
        } else if (state.isLoading) {
            CircularProgressIndicator(color = WiredTheme.colors.accent)
        }
    }
}

/** The sections of a loaded account's [detail], leaving out the policies when its server has none. */
@Composable
private fun UserBody(
    detail: AdminUserDetail,
    isBusy: Boolean,
    now: Instant,
    actions: UserActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(SPACING)) {
        UserAbout(user = detail.user, now = now, onOpenProfile = actions.onOpenProfile)
        UserActionButtons(detail = detail, isBusy = isBusy, onPerform = actions.onPerform)
        if (detail.policies.isNotEmpty()) {
            UserPolicies(detail = detail, isBusy = isBusy, onTogglePolicy = actions.onTogglePolicy)
        }
    }
}
