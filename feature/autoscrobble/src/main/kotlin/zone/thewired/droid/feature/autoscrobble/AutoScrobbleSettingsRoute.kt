package zone.thewired.droid.feature.autoscrobble

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** The auto-scrobble settings wired to [viewModel], opening the system pages they point to. */
@Composable
public fun AutoScrobbleSettingsRoute(
    viewModel: AutoScrobbleSettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // The reader comes back here from system settings, where access may have changed.
    LifecycleResumeEffect(viewModel) {
        viewModel.recheck()
        onPauseOrDispose {}
    }
    val context = LocalContext.current
    // A refusal changes nothing: listens still work, only the heads-up to check one is lost.
    val permission =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission(),
            onResult = {},
        )
    val actions =
        remember(viewModel, context, permission) {
            AutoScrobbleSettingsActions(
                onSetEnabled = { isEnabled ->
                    if (isEnabled && needsNotificationPermission(context)) {
                        permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    viewModel.setEnabled(isEnabled)
                },
                onOpenAccess = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
                onOpenAppInfo = { context.startActivity(appInfoIntent(context.packageName)) },
                onRecheck = viewModel::recheck,
                onSetBypassed = viewModel::setPriorityBypassed,
                onSelectVisibility = viewModel::setVisibility,
                onSetPlayerMode = viewModel::setPlayerMode,
                onSetAccountOn = viewModel::setAccountOn,
                onSetAccountPlayer = viewModel::setAccountPlayer,
            )
        }
    AutoScrobbleSettingsScreen(state = state, actions = actions, modifier = modifier)
}

/** The system's info page of the app [packageName], where restricted settings are allowed. */
private fun appInfoIntent(packageName: String): Intent =
    Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null),
    )
