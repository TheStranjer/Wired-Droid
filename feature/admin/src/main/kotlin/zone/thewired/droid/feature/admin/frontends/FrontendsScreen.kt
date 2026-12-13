package zone.thewired.droid.feature.admin.frontends

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.ErrorBanner
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.ui.post.label
import zone.thewired.droid.feature.admin.R

/** The space around the empty message. */
private val SCREEN_PADDING = 12.dp

/** The space beside the notice. */
private val NOTICE_SIDE_PADDING = 16.dp

/** The smallest the notice is, so it is always big enough to tap. */
private val MIN_NOTICE_HEIGHT = 48.dp

/** The frontends the server knows, each with what is installed and buttons to install it or make it the default. */
@Composable
public fun FrontendsScreen(
    account: String?,
    state: FrontendsUiState,
    actions: FrontendsActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(WiredTheme.colors.background).safeDrawingPadding()) {
        ScreenHeader(
            title = stringResource(R.string.admin_section_frontends),
            onBack = actions.onBack,
            account = account,
        )
        state.error?.let { error ->
            ErrorBanner(
                message = error.label(),
                onDismiss = actions.onDismiss,
                onRetry = actions.onRetry.takeIf { state.frontends.isEmpty() },
                retryLabel = stringResource(R.string.admin_report_retry),
            )
        }
        state.notice?.let { Notice(notice = it, onDismiss = actions.onDismiss) }
        if (!state.isLoading && state.frontends.isEmpty()) {
            Text(
                text = stringResource(R.string.admin_frontends_empty),
                modifier = Modifier.padding(SCREEN_PADDING),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(items = state.frontends, key = { it.name }) { frontend ->
                FrontendRow(
                    frontend = frontend,
                    isBusy = state.isBusy,
                    onInstall = { actions.onInstall(frontend) },
                    onMakeDefault = { actions.onMakeDefault(frontend) },
                )
            }
        }
    }
}

/**
 * The string resource that says what this notice is about, and the frontend's name that goes in it. Kept out of
 * the composable, where the branch the compiler adds to an exhaustive `when` would count as a line no test can run.
 */
private fun FrontendNotice.sentence(): Pair<Int, String> =
    when (this) {
        is FrontendNotice.Installed -> R.string.admin_frontend_done_install to name
        is FrontendNotice.MadeDefault -> R.string.admin_frontend_done_default to name
    }

/** Says what was last done; tapping it calls [onDismiss]. */
@Composable
private fun Notice(
    notice: FrontendNotice,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (sentence, name) = notice.sentence()
    val text = stringResource(sentence, name)
    Text(
        text = text,
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = MIN_NOTICE_HEIGHT)
                .clickable(onClickLabel = text, onClick = onDismiss)
                .padding(horizontal = NOTICE_SIDE_PADDING),
        color = WiredTheme.colors.dim,
        style = MaterialTheme.typography.bodyMedium,
    )
}
