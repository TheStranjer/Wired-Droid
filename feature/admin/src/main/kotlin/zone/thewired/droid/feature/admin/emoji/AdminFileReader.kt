package zone.thewired.droid.feature.admin.emoji

import zone.thewired.droid.core.protocol.session.MediaUpload

/** Reads files the admin picks (emoji images, pack archives) so they can be uploaded. */
public fun interface AdminFileReader {
    /** The file at [uri] with its name and type, or null when it cannot be read; its description is empty. */
    public suspend fun read(uri: String): MediaUpload?
}
