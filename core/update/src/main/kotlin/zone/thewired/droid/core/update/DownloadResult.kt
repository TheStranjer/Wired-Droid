package zone.thewired.droid.core.update

import java.io.File

/** What downloading a release's APK came to. */
public sealed interface DownloadResult {
    /** The APK is in [file] and its hash is the release's. */
    public data class Done(
        val file: File,
    ) : DownloadResult

    /** There is no usable APK, for the given [reason]. */
    public data class Failed(
        val reason: DownloadFailure,
    ) : DownloadResult
}

/** Why a download failed. */
public enum class DownloadFailure {
    /** The server never answered or the answer was cut off. */
    Network,

    /** The server answered with something other than a success status. */
    Refused,

    /** What arrived doesn't have the release's SHA-256. */
    ChecksumMismatch,

    /** The file couldn't be written on the device. */
    Storage,
}
