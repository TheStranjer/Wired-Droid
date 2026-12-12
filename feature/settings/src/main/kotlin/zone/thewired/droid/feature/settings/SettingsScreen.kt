package zone.thewired.droid.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.datastore.AppSettings
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.isStaffOnly
import zone.thewired.droid.core.push.PushStatus
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import zone.thewired.droid.core.update.UpdateStatus

/**
 * The settings: a heading with a back button, the way to the accounts screen, the way to the admin panel for
 * staff, the theme, what to display, the text size, the way to the content filters when an account is active,
 * push notifications with where they stand ([pushStatus]), whether and how old listens show on posts, whether
 * listen history names their app, the way to the auto-scrobble settings, the app's own updates with where they
 * stand ([updateStatus]) and the diagnostics to save or share when reporting a problem. It only reports what
 * the person chose, to [actions]; [SettingsRoute] connects it to the view model.
 */
@Composable
public fun SettingsScreen(
    settings: AppSettings,
    pushStatus: PushStatus,
    actions: SettingsActions,
    modifier: Modifier = Modifier,
    updateStatus: UpdateStatus = UpdateStatus.Idle,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(WiredTheme.colors.background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ScreenHeader(title = stringResource(R.string.settings_header), onBack = actions.onBack)
        PromptHeader(title = stringResource(R.string.settings_accounts))
        BracketButton(label = stringResource(R.string.settings_manage_accounts), onClick = actions.onOpenAccounts)
        AdminButton(onOpenAdmin = actions.onOpenAdmin)
        ThemeSection(selected = themeWithId(settings.themeId), onSelectTheme = actions.onSelectTheme)
        PromptHeader(title = stringResource(R.string.settings_display))
        SwitchRow(
            label = stringResource(R.string.settings_avatars),
            isChecked = settings.areAvatarsShown,
            onCheckedChange = actions.onSetAvatars,
        )
        SwitchRow(
            label = stringResource(R.string.settings_media),
            isChecked = settings.isMediaShown,
            onCheckedChange = actions.onSetMedia,
        )
        TextSizeSection(percent = settings.textScalePercent, onSetTextScale = actions.onSetTextScale)
        actions.onOpenFilters?.let {
            BracketButton(label = stringResource(R.string.settings_filters), onClick = it)
        }
        actions.onOpenConnected?.let {
            BracketButton(label = stringResource(R.string.settings_connected), onClick = it)
        }
        PushSection(isEnabled = settings.isPushEnabled, status = pushStatus, onSetPush = actions.onSetPush)
        PromptHeader(title = stringResource(R.string.settings_listening))
        ListenDisplaySection(
            settings = settings,
            onShowChange = actions.onSetListensShown,
            onSetMaxAge = actions.onSetListenMaxAge,
            onSourceShownChange = actions.onSetListenSourceShown,
        )
        BracketButton(label = stringResource(R.string.settings_autoscrobble), onClick = actions.onOpenAutoScrobble)
        UpdateSection(settings = settings, status = updateStatus, actions = actions)
        PromptHeader(title = stringResource(R.string.settings_diagnostics))
        Text(
            text = stringResource(R.string.settings_diagnostics_body),
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.bodyMedium,
        )
        BracketButton(label = stringResource(R.string.settings_save_logs), onClick = actions.onSaveLogs)
        BracketButton(label = stringResource(R.string.settings_share_logs), onClick = actions.onShareLogs)
    }
}

/** The push notifications: their switch, on when [isEnabled], and where push stands ([status]). */
@Composable
private fun PushSection(
    isEnabled: Boolean,
    status: PushStatus,
    onSetPush: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PromptHeader(title = stringResource(R.string.settings_push))
        SwitchRow(
            label = stringResource(R.string.settings_push_switch),
            isChecked = isEnabled,
            onCheckedChange = onSetPush,
        )
        Text(
            text = pushStatusText(status),
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/**
 * The way into the admin panel through [onOpenAdmin]: shown only when there is an active account (the lambda is
 * not null) and that account has an admin capability, so it stays hidden from everyone who is not staff.
 */
@Composable
private fun AdminButton(
    onOpenAdmin: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val isStaff = LocalAccountCapabilities.current.features.any { it.isStaffOnly }
    if (onOpenAdmin != null && isStaff) {
        BracketButton(label = stringResource(R.string.settings_admin), onClick = onOpenAdmin, modifier = modifier)
    }
}
