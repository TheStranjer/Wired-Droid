package zone.thewired.droid.feature.compose

import zone.thewired.droid.core.protocol.session.MediaUpload

/** Reads a file the reader picked, so the composer can upload it. */
public fun interface MediaReader {
    /** The file at [uri] with its name and type, or null when it cannot be read; its description is empty. */
    public suspend fun read(uri: String): MediaUpload?
}
