package zone.thewired.droid.core.update

import kotlinx.coroutines.flow.MutableStateFlow
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink

/** The tag the breadcrumbs of an install are written under, the coordinator's. */
private const val TAG = "UpdateCoordinator"

/**
 * The install half of [UpdateCoordinator]: moves [status] while a release is
 * downloaded and installed through [installation], writing breadcrumbs to [log].
 */
internal class InstallRun(
    private val installation: UpdateInstallation,
    private val status: MutableStateFlow<UpdateStatus>,
    private val log: LogSink,
) {
    /** Downloads the APK of [release] and, when it checks out, hands it to the installer. */
    suspend fun install(release: LatestRelease) {
        val result =
            installation.downloader.download(release) { bytes ->
                status.value = UpdateStatus.Downloading(release = release, bytesRead = bytes)
            }
        when (result) {
            is DownloadResult.Done -> {
                status.value = UpdateStatus.Installing(release)
                installation.installer.install(result.file)
            }

            is DownloadResult.Failed -> {
                crumb("install failed: ${result.reason}")
                status.value = UpdateStatus.InstallFailed(release = release, reason = failureOf(result.reason))
            }
        }
    }

    /** Applies every outcome the installer reports, for as long as the caller lives. */
    suspend fun listen() {
        installation.results.collect { apply(it) }
    }

    /** Moves the status to match [outcome]; a failure only counts while an install is under way. */
    private fun apply(outcome: InstallOutcome) {
        val current = status.value
        when (outcome) {
            is InstallOutcome.Installed -> {
                crumb("installed")
                status.value = UpdateStatus.UpToDate
            }

            is InstallOutcome.Failed -> {
                crumb("install failed: ${outcome.message.orEmpty()}")
                if (current is UpdateStatus.Installing) {
                    status.value =
                        UpdateStatus.InstallFailed(release = current.release, reason = InstallFailure.Rejected)
                }
            }
        }
    }

    /** The install failure that a download failure for [reason] is shown as. */
    private fun failureOf(reason: DownloadFailure): InstallFailure =
        when (reason) {
            DownloadFailure.Network -> InstallFailure.Network
            DownloadFailure.Refused -> InstallFailure.Refused
            DownloadFailure.ChecksumMismatch -> InstallFailure.ChecksumMismatch
            DownloadFailure.Storage -> InstallFailure.Storage
        }

    /** Writes [message] to the log at debug level. */
    private fun crumb(message: String) {
        log.log(level = LogLevel.Debug, tag = TAG, message = message)
    }
}
