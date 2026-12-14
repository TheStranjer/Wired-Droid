package zone.thewired.droid.feature.admin.connected

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.ErrorBanner
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.ConnectedStatus
import zone.thewired.droid.core.ui.post.label
import zone.thewired.droid.feature.admin.R

/** The space around the empty message. */
private val SCREEN_PADDING = 12.dp

/**
 * How the server's Connected ranking is doing, in groups, with a refresh button. [onChangeSettings] opens where the
 * mode is changed; the mode group has a button for it only when it is given.
 */
@Composable
public fun ConnectedStatusScreen(
    account: String?,
    state: ConnectedStatusUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    onChangeSettings: (() -> Unit)? = null,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(WiredTheme.colors.background)
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState()),
    ) {
        ScreenHeader(title = stringResource(R.string.admin_section_connected), onBack = onBack, account = account) {
            BracketButton(
                label = stringResource(R.string.admin_stats_refresh),
                onClick = onRefresh,
                enabled = !state.isLoading,
            )
        }
        state.error?.let { error ->
            ErrorBanner(
                message = error.label(),
                onRetry = onRefresh,
                retryLabel = stringResource(R.string.admin_report_retry),
            )
        }
        state.status?.let { StatusReport(status = it, onChangeSettings = onChangeSettings) }
        if (state.status == null && !state.isLoading && state.error == null) {
            Text(
                text = stringResource(R.string.admin_connected_empty),
                modifier = Modifier.padding(SCREEN_PADDING),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** Every group of the report [status]; a block the server does not send has no group. */
@Composable
private fun StatusReport(
    status: ConnectedStatus,
    modifier: Modifier = Modifier,
    onChangeSettings: (() -> Unit)? = null,
) {
    Column(modifier = modifier) {
        ModeGroup(mode = status.mode, onChangeSettings = onChangeSettings)
        EmbeddingGroup(title = R.string.admin_connected_text_model, status = status.text)
        EmbeddingGroup(title = R.string.admin_connected_image_model, status = status.image)
        status.learning?.let { LearningGroup(learning = it) }
        status.followsFromConnected?.let { DiscoveryGroup(follows = it) }
    }
}

/**
 * The ranking mode the server is in, in words; a mode the app does not know shows as the server names it. With
 * [onChangeSettings], a button under it asks to change it.
 */
@Composable
private fun ModeGroup(
    mode: String,
    modifier: Modifier = Modifier,
    onChangeSettings: (() -> Unit)? = null,
) {
    Column(modifier = modifier) {
        GroupHeader(title = R.string.admin_connected_mode)
        StatusRow(label = stringResource(R.string.admin_connected_mode), value = modeWords(mode))
        if (onChangeSettings != null) {
            BracketButton(label = stringResource(R.string.admin_connected_change), onClick = onChangeSettings)
        }
    }
}

/** What Connected led to: the follows made from it. */
@Composable
private fun DiscoveryGroup(
    follows: Long,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        GroupHeader(title = R.string.admin_connected_discovery)
        StatusRow(label = stringResource(R.string.admin_connected_follows), value = follows.grouped())
    }
}

/** The ranking mode [mode] in words. */
@Composable
@ReadOnlyComposable
private fun modeWords(mode: String): String =
    when (mode) {
        "off" -> stringResource(R.string.admin_connected_mode_off)
        "passive" -> stringResource(R.string.admin_connected_mode_passive)
        "crawl" -> stringResource(R.string.admin_connected_mode_crawl)
        else -> mode
    }
