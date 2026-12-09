package zone.thewired.droid.core.update

/** Where the updater stands, for Settings to show. */
public sealed interface UpdateStatus {
    /** This copy never updates itself, for the given [blocker]. */
    public data class Off(
        val blocker: UpdateBlocker,
    ) : UpdateStatus

    /** The updater may run and is not doing anything. */
    public data object Idle : UpdateStatus

    /** A check is running. */
    public data object Checking : UpdateStatus

    /** The last check found no newer release. */
    public data object UpToDate : UpdateStatus

    /** The last check found [release], which is newer than this copy. */
    public data class Available(
        val release: LatestRelease,
    ) : UpdateStatus

    /** The last check failed, for the given [reason]. */
    public data class CheckFailed(
        val reason: LookupFailure,
    ) : UpdateStatus

    /** The APK of [release] is being downloaded; [bytesRead] bytes have arrived. */
    public data class Downloading(
        val release: LatestRelease,
        val bytesRead: Long,
    ) : UpdateStatus

    /** The APK of [release] was handed to the system's installer. */
    public data class Installing(
        val release: LatestRelease,
    ) : UpdateStatus

    /** [release] was not installed, for the given [reason]. */
    public data class InstallFailed(
        val release: LatestRelease,
        val reason: InstallFailure,
    ) : UpdateStatus
}

/** Whether no check may start from this status: the updater is off, checking or installing. */
internal fun UpdateStatus.isCheckBlocked(): Boolean =
    when (this) {
        is UpdateStatus.Off,
        is UpdateStatus.Downloading,
        is UpdateStatus.Installing,
        UpdateStatus.Checking,
        -> true

        is UpdateStatus.Available,
        is UpdateStatus.CheckFailed,
        is UpdateStatus.InstallFailed,
        UpdateStatus.UpToDate,
        UpdateStatus.Idle,
        -> false
    }

/** Why a release was not installed. */
public enum class InstallFailure {
    /** The download never got an answer or was cut off. */
    Network,

    /** The server answered the download with something other than a success status. */
    Refused,

    /** What arrived doesn't have the release's SHA-256. */
    ChecksumMismatch,

    /** The APK couldn't be written on the device. */
    Storage,

    /** The system's installer didn't install it, or the reader declined. */
    Rejected,
}
