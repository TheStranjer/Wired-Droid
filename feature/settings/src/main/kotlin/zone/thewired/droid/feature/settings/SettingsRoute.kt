package zone.thewired.droid.feature.settings

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.io.OutputStream

/**
 * The settings screen wired to [viewModel]: it shows the stored settings, saves what the person
 * changes, and opens the system file picker or share sheet when the view model asks to save or share the
 * diagnostics.
 * [onOpenAutoScrobble] is called when the person asks for the auto-scrobble settings, [onOpenAccounts]
 * when they ask to manage the accounts, and [onBack] leaves the settings. [onOpenFilters] opens the active
 * account's content filters; null hides the button. [onOpenAdmin] opens the active account's admin panel; null
 * hides the button. [onOpenConnectedTimeline] opens the active account's Connected weights; null hides the button.
 */
@Composable
public fun SettingsRoute(
    viewModel: SettingsViewModel,
    onOpenAutoScrobble: () -> Unit,
    onOpenAccounts: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenFilters: (() -> Unit)? = null,
    onOpenAdmin: (() -> Unit)? = null,
    onOpenConnectedTimeline: (() -> Unit)? = null,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val pushStatus by viewModel.pushStatus.collectAsStateWithLifecycle()
    val updateStatus by viewModel.updateStatus.collectAsStateWithLifecycle()
    SettingsEventEffect(onWriteLogs = viewModel::writeLogs, events = viewModel.events)
    val onSetPush = rememberPushSwitch(viewModel)
    val actions =
        remember(
            viewModel,
            onSetPush,
            onOpenAutoScrobble,
            onOpenAccounts,
            onBack,
            onOpenFilters,
            onOpenAdmin,
            onOpenConnectedTimeline,
        ) {
            SettingsActions(
                onSelectTheme = viewModel::selectTheme,
                onSetAvatars = viewModel::setAvatarsShown,
                onSetMedia = viewModel::setMediaShown,
                onSetPush = onSetPush,
                onSetListensShown = viewModel::setListensShown,
                onSetListenMaxAge = viewModel::setListenMaxAge,
                onSetListenSourceShown = viewModel::setListenSourceShown,
                onSaveLogs = viewModel::saveLogs,
                onShareLogs = viewModel::shareLogs,
                onOpenAutoScrobble = onOpenAutoScrobble,
                onBack = onBack,
                onOpenFilters = onOpenFilters,
                onOpenConnected = onOpenConnectedTimeline,
                onOpenAdmin = onOpenAdmin,
                onOpenAccounts = onOpenAccounts,
                onSetUpdateCheck = viewModel::setUpdateCheckEnabled,
                onCheckForUpdates = viewModel::checkForUpdates,
                onInstallUpdate = viewModel::installUpdate,
                onSetTextScale = viewModel::setTextScalePercent,
            )
        }
    SettingsScreen(
        settings = settings,
        pushStatus = pushStatus,
        actions = actions,
        modifier = modifier,
        updateStatus = updateStatus,
    )
}

/**
 * What the push switch does through [viewModel]: turning push on first asks for the notification permission
 * where Android needs it.
 */
@Composable
private fun rememberPushSwitch(viewModel: SettingsViewModel): (Boolean) -> Unit {
    val context = LocalContext.current
    val permission =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission(),
            onResult = viewModel::onNotificationPermission,
        )
    return remember(viewModel, context, permission) {
        { isEnabled ->
            if (isEnabled && needsNotificationPermission(context)) {
                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.setPushEnabled(isEnabled)
            }
        }
    }
}

/**
 * Does what [events] ask: shares the log as a file, or asks where to save it and then has [onWriteLogs]
 * write it to the file the person picked.
 */
@Composable
private fun SettingsEventEffect(
    onWriteLogs: suspend (OutputStream) -> Unit,
    events: Flow<SettingsEvent>,
) {
    val context = LocalContext.current
    val logFiles = remember(context) { LogFiles(context) }
    val scope = rememberCoroutineScope()
    val save =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
            if (uri != null) scope.launch { context.contentResolver.openOutputStream(uri)?.use { onWriteLogs(it) } }
        }
    LaunchedEffect(events, context) {
        events.collect { event ->
            when (event) {
                is SettingsEvent.ShareLogs -> {
                    context.startActivity(logFiles.shareIntent(text = event.text, fileName = event.fileName))
                }

                is SettingsEvent.PickLogFile -> {
                    save.launch(event.fileName)
                }
            }
        }
    }
}
