package zone.thewired.droid.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.datastore.AppSettings
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.update.InstallFailure
import zone.thewired.droid.core.update.LookupFailure
import zone.thewired.droid.core.update.UpdateBlocker
import zone.thewired.droid.core.update.UpdateStatus

/** The whole of a download, in percent. */
private const val PERCENT = 100L

/**
 * The app's own updates: the daily check's switch, where the updater stands ([status]) and the buttons that
 * check now or install the release that is out. A copy that never updates itself only says why.
 */
@Composable
internal fun UpdateSection(
    settings: AppSettings,
    status: UpdateStatus,
    actions: SettingsActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PromptHeader(title = stringResource(R.string.settings_updates))
        val isOff = status is UpdateStatus.Off
        val isBusy =
            status == UpdateStatus.Checking ||
                status is UpdateStatus.Downloading ||
                status is UpdateStatus.Installing
        if (!isOff) {
            SwitchRow(
                label = stringResource(R.string.settings_updates_switch),
                isChecked = settings.isUpdateCheckEnabled,
                onCheckedChange = actions.onSetUpdateCheck,
            )
        }
        Text(
            text = updateStatusText(status),
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.bodyMedium,
        )
        if (status is UpdateStatus.Available) {
            BracketButton(
                label = stringResource(R.string.settings_updates_install),
                onClick = actions.onInstallUpdate,
            )
        }
        if (!isOff && !isBusy) {
            BracketButton(label = stringResource(R.string.settings_updates_check), onClick = actions.onCheckForUpdates)
        }
    }
}

/** The sentence that tells the person where the updater stands. */
@Composable
@ReadOnlyComposable
internal fun updateStatusText(status: UpdateStatus): String =
    when {
        status is UpdateStatus.Off -> {
            offText(status.blocker)
        }

        status == UpdateStatus.Checking -> {
            stringResource(R.string.settings_updates_checking)
        }

        status == UpdateStatus.UpToDate -> {
            stringResource(R.string.settings_updates_up_to_date)
        }

        status is UpdateStatus.Available -> {
            stringResource(R.string.settings_updates_available, status.release.version.name)
        }

        status is UpdateStatus.CheckFailed -> {
            checkFailureText(status.reason)
        }

        status is UpdateStatus.Downloading -> {
            stringResource(
                R.string.settings_updates_downloading,
                status.release.version.name,
                downloadedPercent(status),
            )
        }

        status is UpdateStatus.Installing -> {
            stringResource(R.string.settings_updates_installing, status.release.version.name)
        }

        status is UpdateStatus.InstallFailed -> {
            stringResource(
                R.string.settings_updates_install_failed,
                status.release.version.name,
                installFailureText(status.reason),
            )
        }

        else -> {
            stringResource(R.string.settings_updates_idle)
        }
    }

/** Why this copy never updates itself. */
@Composable
@ReadOnlyComposable
private fun offText(blocker: UpdateBlocker): String =
    stringResource(
        when (blocker) {
            UpdateBlocker.StoreInstall -> R.string.settings_updates_off_store
            UpdateBlocker.OtherBuild -> R.string.settings_updates_off_build
        },
    )

/** Why the last check failed. */
@Composable
@ReadOnlyComposable
private fun checkFailureText(reason: LookupFailure): String =
    stringResource(
        when (reason) {
            LookupFailure.Malformed -> R.string.settings_updates_failed_malformed
            LookupFailure.Network, LookupFailure.Refused -> R.string.settings_updates_failed
        },
    )

/** How much of the APK has arrived, from 0 to 100; 0 while the release gives no size. */
private fun downloadedPercent(status: UpdateStatus.Downloading): Int {
    val size = status.release.apkSize
    val percent = if (size == 0L) 0L else status.bytesRead * PERCENT / size
    return percent.coerceIn(minimumValue = 0L, maximumValue = PERCENT).toInt()
}

/** Why the release was not installed, as the end of the failure's sentence. */
@Composable
@ReadOnlyComposable
private fun installFailureText(reason: InstallFailure): String =
    stringResource(
        when (reason) {
            InstallFailure.Network -> R.string.settings_updates_reason_network
            InstallFailure.Refused -> R.string.settings_updates_reason_refused
            InstallFailure.ChecksumMismatch -> R.string.settings_updates_reason_checksum
            InstallFailure.Storage -> R.string.settings_updates_reason_storage
            InstallFailure.Rejected -> R.string.settings_updates_reason_rejected
        },
    )
