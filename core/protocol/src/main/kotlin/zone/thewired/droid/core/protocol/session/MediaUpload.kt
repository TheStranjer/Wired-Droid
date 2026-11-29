package zone.thewired.droid.core.protocol.session

import java.util.Objects

/**
 * A file the user is attaching to a post.
 *
 * Not a data class: arrays break data-class equality, so equality compares the bytes by content.
 */
public class MediaUpload(
    /** The file's name. */
    public val fileName: String,
    /** The file's MIME type. */
    public val mimeType: String,
    /** The alternative text for people who cannot see the file; may be empty. */
    public val description: String,
    /** The file's content. */
    public val bytes: ByteArray,
) {
    /** Whether the file has no content. */
    public fun isEmpty(): Boolean = bytes.isEmpty()

    override fun equals(other: Any?): Boolean =
        other is MediaUpload &&
            fileName == other.fileName &&
            mimeType == other.mimeType &&
            description == other.description &&
            bytes.contentEquals(other.bytes)

    override fun hashCode(): Int = Objects.hash(fileName, mimeType, description, bytes.contentHashCode())

    override fun toString(): String = "MediaUpload(fileName=$fileName, mimeType=$mimeType, bytes=${bytes.size})"
}
