package zone.thewired.droid.core.ui.media

/** Something that downloads files in the background; the system's download manager, or a fake in tests. */
public interface DownloadQueue {
    /** Starts downloading [download] and returns the id to ask about it with [state]. */
    public fun enqueue(download: MediaDownload): Long

    /** How the download [id] is doing. */
    public fun state(id: Long): DownloadState
}

/** A file to download from [url], called [title] while it downloads, and put in [target]. */
public data class MediaDownload(
    /** The address to fetch. */
    val url: String,
    /** The name shown for the download and given to the file. */
    val title: String,
    /** Where the file is put. */
    val target: DownloadTarget,
)

/** Where a download puts its file. */
public sealed interface DownloadTarget {
    /** A shared folder such as Pictures, under [subPath]; shown in the notification shade. */
    public data class Shared(
        /** The shared folder, such as `Pictures`. */
        val folder: String,
        /** The path of the file inside [folder]. */
        val subPath: String,
    ) : DownloadTarget

    /** The app's own external files, under Download/[subPath]; downloaded quietly. */
    public data class AppFiles(
        /** The path of the file inside the app's Download folder. */
        val subPath: String,
    ) : DownloadTarget
}

/** How far a download has got. */
public enum class DownloadState {
    /** Still waiting or downloading. */
    Running,

    /** The file is complete. */
    Done,

    /** The download failed, or is not known. */
    Failed,
}
