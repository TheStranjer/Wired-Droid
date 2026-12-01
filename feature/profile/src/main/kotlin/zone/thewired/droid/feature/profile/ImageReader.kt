package zone.thewired.droid.feature.profile

import zone.thewired.droid.core.protocol.session.MediaUpload

/** Reads an image the person picked, so the profile editor can upload it. */
public fun interface ImageReader {
    /** The file at [uri] with its name and type, or null when it cannot be read; its description is empty. */
    public suspend fun read(uri: String): MediaUpload?
}
