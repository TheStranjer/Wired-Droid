package zone.thewired.droid.core.update

/** What asking GitHub for the latest release came to. */
public sealed interface ReleaseLookupResult {
    /** The lookup worked and [release] is the latest release. */
    public data class Found(
        val release: LatestRelease,
    ) : ReleaseLookupResult

    /** The lookup didn't work, for the given [reason]. */
    public data class Failed(
        val reason: LookupFailure,
    ) : ReleaseLookupResult
}

/**
 * The latest release: its [version], its [notes] (empty when it has none), and
 * the APK to install, with its file name [apkName], download address [apkUrl],
 * size in bytes [apkSize] and SHA-256 hash [sha256] (lowercase hex).
 */
public data class LatestRelease(
    val version: ReleaseVersion,
    val notes: String,
    val apkName: String,
    val apkUrl: String,
    val apkSize: Long,
    val sha256: String,
)

/** Why a lookup failed. */
public enum class LookupFailure {
    /** The request never got an answer: the device is offline or the server timed out. */
    Network,

    /** The server answered with something other than a success status. */
    Refused,

    /** The answer wasn't a release we can use. */
    Malformed,
}
