package zone.thewired.droid.core.ui.media

import android.os.Environment
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.model.MediaType

/** The folder, inside the shared folder for each type of file, that holds everything this app saves. */
internal const val MEDIA_SUBFOLDER = "Wired Droid"

/** The most characters a saved file's name may have. */
private const val MAX_NAME_LENGTH = 100

/** The most characters of a file's extension kept when its name is too long. */
private const val MAX_EXTENSION_LENGTH = 10

/** Every character a file name may not hold. */
private val UNSAFE_CHARACTERS = Regex("[^A-Za-z0-9._-]")

/** [text] with every character a file name may not hold turned into `_`. */
private fun sanitized(text: String): String = UNSAFE_CHARACTERS.replace(input = text, replacement = "_")

/** The extension of a file made from a [type] whose address names no file. */
private fun fallbackExtension(type: MediaType): String =
    when (type) {
        MediaType.Image -> "jpg"
        MediaType.Video, MediaType.Gifv -> "mp4"
        MediaType.Audio -> "mp3"
        MediaType.Unknown -> "bin"
    }

/**
 * The name to save [media] under: the last part of its address, safe to use in a path, or, when the address
 * names no file, the attachment's id with an extension for its type. At most 100 characters, extension kept.
 */
internal fun mediaFileName(media: MediaAttachment): String {
    val last =
        media.url
            .substringBefore('#')
            .substringBefore('?')
            .substringAfterLast('/')
    val fromUrl = sanitized(last)
    val name =
        if (fromUrl.trim('.').isEmpty() || '.' !in fromUrl) {
            sanitized("${media.id}.${fallbackExtension(media.type)}")
        } else {
            fromUrl
        }
    if (name.length <= MAX_NAME_LENGTH) return name
    val extension = name.substringAfterLast('.').take(MAX_EXTENSION_LENGTH)
    return name.substringBeforeLast('.').take(MAX_NAME_LENGTH - extension.length - 1) + "." + extension
}

/** The shared storage folder that files of [type] are saved in. */
internal fun mediaFolder(type: MediaType): String =
    when (type) {
        MediaType.Image -> Environment.DIRECTORY_PICTURES
        MediaType.Video, MediaType.Gifv -> Environment.DIRECTORY_MOVIES
        MediaType.Audio -> Environment.DIRECTORY_MUSIC
        MediaType.Unknown -> Environment.DIRECTORY_DOWNLOADS
    }

/** The MIME type to offer a file of [type] to other apps as. */
internal fun mediaMimeType(type: MediaType): String =
    when (type) {
        MediaType.Image -> "image/*"
        MediaType.Video, MediaType.Gifv -> "video/*"
        MediaType.Audio -> "audio/*"
        MediaType.Unknown -> "*/*"
    }
