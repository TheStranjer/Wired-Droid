package zone.thewired.droid.feature.profile

import kotlinx.coroutines.CompletableDeferred
import zone.thewired.droid.core.protocol.session.MediaUpload

/**
 * A reader that serves a small PNG named after the end of each URI, except the URIs in [unreadable].
 * While [gate] is set, reading waits for it, so a test can act while a file is being read.
 */
class FakeImageReader : ImageReader {
    /** The URIs that cannot be read. */
    val unreadable: MutableSet<String> = mutableSetOf()

    /** Every URI read so far, in order. */
    val reads: MutableList<String> = mutableListOf()

    /** When set, every read waits until it completes. */
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun read(uri: String): MediaUpload? {
        reads += uri
        gate?.await()
        return if (uri in unreadable) null else upload(uri)
    }

    companion object {
        /** The upload this reader makes of the file at [uri]. */
        fun upload(uri: String): MediaUpload =
            MediaUpload(
                fileName = uri.substringAfterLast('/'),
                mimeType = "image/png",
                description = "",
                bytes = byteArrayOf(1, 2, 3),
            )
    }
}
