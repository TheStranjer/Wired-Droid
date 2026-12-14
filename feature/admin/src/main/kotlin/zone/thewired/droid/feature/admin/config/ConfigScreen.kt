package zone.thewired.droid.feature.admin.config

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.ErrorBanner
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminConfigSnapshot
import zone.thewired.droid.core.protocol.admin.ConfigSetting
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import zone.thewired.droid.core.ui.post.label
import zone.thewired.droid.feature.admin.R

/** The space around a message that stands in for settings. */
private val MESSAGE_PADDING = 16.dp

/** The room before the first tab. */
private val TAB_EDGE_PADDING = 8.dp

/** The HTTP statuses of a change the server read and will not take. */
private val REFUSED_STATUSES = setOf(400, 422)

/**
 * The config of an account's server, one tab at a time: the tabs that have something to show, a bar to apply or
 * discard unsaved changes, and a banner to restart the server when a change waits for it. [handle] names the account
 * in the header. A server that keeps its config in a file only gets a message saying so. [tabs] stands in for
 * [CONFIG_TABS] when given. With [isOpenedOnConnected] the connected tab starts selected, when it shows.
 */
@Composable
internal fun ConfigScreen(
    state: ConfigUiState,
    handle: String?,
    actions: ConfigActions,
    modifier: Modifier = Modifier,
    tabs: ConfigTabList? = null,
    isOpenedOnConnected: Boolean = false,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(WiredTheme.colors.background)
                .safeDrawingPadding(),
    ) {
        ScreenHeader(
            title = stringResource(R.string.admin_section_config),
            onBack = actions.onBack,
            account = handle,
        )
        val error = state.error
        if (error != null) {
            ConfigError(error = error, actions = actions)
        }
        if (error !is SessionError.Unsupported) {
            ConfigBody(
                state = state,
                actions = actions,
                tabs = tabs ?: ConfigTabList(CONFIG_TABS),
                isOpenedOnConnected = isOpenedOnConnected,
            )
        }
    }
}

/** What went wrong: where to change a file-kept config, why a change was refused, or a failure to retry. */
@Composable
private fun ConfigError(
    error: SessionError,
    actions: ConfigActions,
) {
    val refusal = error.refusalReason()
    when {
        error is SessionError.Unsupported -> {
            ConfigMessage(text = stringResource(R.string.admin_config_file_only))
        }

        refusal != null -> {
            ErrorBanner(
                message = stringResource(R.string.admin_config_refused, refusal),
                onDismiss = actions.onDismissError,
            )
        }

        else -> {
            ErrorBanner(
                message = error.label(),
                onRetry = actions.onRetry,
                onDismiss = actions.onDismissError,
                retryLabel = stringResource(R.string.admin_report_retry),
            )
        }
    }
}

/**
 * The server's reason when this error is it refusing a change, else null. Kept out of the composable, where the
 * branch the compiler adds to an exhaustive `when` would count as a line no test can run.
 */
private fun SessionError.refusalReason(): String? =
    when (this) {
        is SessionError.Server -> message.takeIf { status in REFUSED_STATUSES }

        is SessionError.Network,
        SessionError.Unauthorized,
        SessionError.Forbidden,
        SessionError.NotFound,
        is SessionError.Unsupported,
        is SessionError.RateLimited,
        -> null
    }

/** A line the screen says instead of settings, dim when [isDim]. */
@Composable
private fun ConfigMessage(
    text: String,
    modifier: Modifier = Modifier,
    isDim: Boolean = false,
) {
    Text(
        text = text,
        modifier = modifier.padding(MESSAGE_PADDING),
        color = if (isDim) WiredTheme.colors.dim else WiredTheme.colors.foreground,
        style = MaterialTheme.typography.bodyMedium,
    )
}

/** Everything under the header: a spinner until the config is here, then the banner, the tabs and the bar. */
@Composable
private fun ColumnScope.ConfigBody(
    state: ConfigUiState,
    actions: ConfigActions,
    tabs: ConfigTabList,
    isOpenedOnConnected: Boolean,
) {
    val snapshot = state.snapshot
    if (snapshot == null) {
        if (state.isLoading) {
            LoadingIndicator(modifier = Modifier.weight(1f))
        }
    } else {
        if (snapshot.isRebootNeeded) {
            RebootBanner(isBusy = state.isBusy, onRestart = actions.onRestart)
        }
        ConfigSettings(
            state = state,
            snapshot = snapshot,
            actions = actions,
            tabs = tabs,
            isOpenedOnConnected = isOpenedOnConnected,
        )
        if (state.drafts.isNotEmpty()) {
            PendingBar(count = state.drafts.size, isBusy = state.isBusy, actions = actions)
        }
    }
}

/** A spinner in the middle of the room it is given. */
@Composable
private fun LoadingIndicator(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = WiredTheme.colors.accent)
    }
}

/** The tab row and the selected tab's settings, or a line saying there is nothing to configure. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColumnScope.ConfigSettings(
    state: ConfigUiState,
    snapshot: AdminConfigSnapshot,
    actions: ConfigActions,
    tabs: ConfigTabList,
    isOpenedOnConnected: Boolean,
) {
    val visible = tabs.items.visibleFor(snapshot = snapshot, capabilities = LocalAccountCapabilities.current)
    // By title: a visible tab is a copy that lacks the rows the server did not answer.
    val connected = visible.indexOfFirst { it.title == CONNECTED_TAB.title }
    val start = if (isOpenedOnConnected) connected.coerceAtLeast(0) else 0
    var selected by rememberSaveable { mutableIntStateOf(start) }
    if (visible.isEmpty()) {
        ConfigMessage(text = stringResource(R.string.admin_config_nothing), isDim = true)
        return
    }
    val shown = selected.coerceAtMost(visible.lastIndex)
    PrimaryScrollableTabRow(
        selectedTabIndex = shown,
        containerColor = WiredTheme.colors.background,
        contentColor = WiredTheme.colors.accent,
        edgePadding = TAB_EDGE_PADDING,
    ) {
        visible.forEachIndexed { index, tab ->
            Tab(
                selected = index == shown,
                onClick = { selected = index },
                text = { Text(text = stringResource(tab.title), style = MaterialTheme.typography.labelLarge) },
            )
        }
    }
    // Keyed by the tab, so that each one opens at its top.
    key(shown) {
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(items = visible[shown].rows, key = { it.field.toString() }) { row ->
                ConfigSettingRow(
                    row = row,
                    state = state,
                    setting = snapshot.settings.getValue(row.field),
                    actions = actions,
                )
            }
        }
    }
}

/** The widget of one [row], over the server's [setting] and the admin's draft of it. */
@Composable
private fun ConfigSettingRow(
    row: ConfigRow,
    state: ConfigUiState,
    setting: ConfigSetting,
    actions: ConfigActions,
) {
    ConfigFieldRow(
        kind = row.field.kind,
        model =
            ConfigRowModel(
                label = stringResource(row.label),
                value = state.valueOf(row.field) ?: ConfigValue.Empty,
                description = state.descriptions[row.field],
                options = setting.options,
                isEnabled = state.isEnabled(row),
                isChanged = state.isChanged(row.field),
            ),
        onChange = { actions.onEdit(row.field, it) },
        labels = row.labels,
        onReset = setting.isStored.takeIf { it }?.let { { actions.onReset(row.field) } },
    )
}
