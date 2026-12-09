package zone.thewired.droid.core.update

import kotlinx.coroutines.flow.SharedFlow

/**
 * What [UpdateCoordinator] needs to install a release: the [downloader] that
 * gets its APK, the [installer] that installs it, and the [results] of that.
 */
public data class UpdateInstallation(
    public val downloader: ApkDownloader,
    public val installer: ApkInstaller,
    public val results: SharedFlow<InstallOutcome> = InstallResults.outcomes,
)
