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
}
