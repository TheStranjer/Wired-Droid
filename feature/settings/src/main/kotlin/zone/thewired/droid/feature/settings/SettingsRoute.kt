package zone.thewired.droid.feature.settings

import android.Manifest
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * The settings screen wired to [viewModel]: it shows the stored settings, saves what the person
 * changes and opens the system share sheet when the view model asks to share the diagnostics.
 * [onOpenAutoScrobble] is called when the person asks for the auto-scrobble settings, [onOpenAccounts]
 * when they ask to manage the accounts, and [onBack] leaves the settings. [onOpenFilters] opens the active
 * account's content filters; null hides the button.
 */
@Composable
public fun SettingsRoute(
    viewModel: SettingsViewModel,
    onOpenAutoScrobble: () -> Unit,
    onOpenAccounts: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenFilters: (() -> Unit)? = null,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val pushStatus by viewModel.pushStatus.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(viewModel, context) {
        viewModel.events.collect { event ->
            when (event) {
                is SettingsEvent.Share -> context.startActivity(shareIntent(event.text))
            }
        }
    }
    val permission =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission(),
            onResult = viewModel::onNotificationPermission,
        )
    val actions =
        remember(viewModel, context, permission, onOpenAutoScrobble, onOpenAccounts, onBack, onOpenFilters) {
            SettingsActions(
                onSelectTheme = viewModel::selectTheme,
                onSetAvatars = viewModel::setAvatarsShown,
                onSetMedia = viewModel::setMediaShown,
                onSetPush = { isEnabled ->
                    if (isEnabled && needsNotificationPermission(context)) {
                        permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        viewModel.setPushEnabled(isEnabled)
                    }
                },
                onSetListensShown = viewModel::setListensShown,
                onSetListenMaxAge = viewModel::setListenMaxAge,
                onShareLogs = viewModel::shareLogs,
                onOpenAutoScrobble = onOpenAutoScrobble,
                onBack = onBack,
                onOpenFilters = onOpenFilters,
                onOpenAccounts = onOpenAccounts,
            )
        }
    SettingsScreen(
        settings = settings,
        pushStatus = pushStatus,
        actions = actions,
        modifier = modifier,
    )
}

/** The system share sheet offering [text] as plain text. */
private fun shareIntent(text: String): Intent =
    Intent.createChooser(
        Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text),
        null,
    )
