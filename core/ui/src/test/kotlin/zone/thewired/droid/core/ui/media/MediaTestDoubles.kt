package zone.thewired.droid.core.ui.media

import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.model.MediaType

/** Shared fakes of the media file tests. */
internal object MediaTestDoubles {
    /** A [DownloadQueue] that records what it is asked to download and answers [states] in turn, then the last one. */
    class FakeDownloadQueue(
        private val states: List<DownloadState> = listOf(DownloadState.Done),
        private val failure: RuntimeException? = null,
    ) : DownloadQueue {
        val requests = mutableListOf<MediaDownload>()
        var asked = 0
            private set

        override fun enqueue(download: MediaDownload): Long {
            failure?.let { throw it }
            requests += download
            return requests.size.toLong()
        }

        override fun state(id: Long): DownloadState = states[minOf(asked++, states.lastIndex)]
    }
}

/** An attachment of [type] at [url]. */
internal fun attachment(
    url: String,
    type: MediaType = MediaType.Image,
) = MediaAttachment(
    id = "id9",
    type = type,
    url = url,
    previewUrl = null,
    description = null,
    blurhash = null,
    width = null,
    height = null,
)
