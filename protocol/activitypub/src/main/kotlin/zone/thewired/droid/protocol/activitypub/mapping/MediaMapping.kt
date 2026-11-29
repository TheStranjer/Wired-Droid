package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.model.MediaType
import zone.thewired.droid.protocol.activitypub.api.entity.MediaEntity

/** Maps a wire media type name, ignoring case, to a [MediaType]; unknown names become [MediaType.Unknown]. */
internal fun String.toMediaType(): MediaType =
    when (lowercase()) {
        "image" -> MediaType.Image
        "video" -> MediaType.Video
        "gifv" -> MediaType.Gifv
        "audio" -> MediaType.Audio
        else -> MediaType.Unknown
    }

/** Maps this attachment to a [MediaAttachment], taking its size from `meta.original`. */
internal fun MediaEntity.toMedia(): MediaAttachment =
    MediaAttachment(
        id = id,
        type = type.toMediaType(),
        url = url.nullIfBlank() ?: remoteUrl.nullIfBlank().orEmpty(),
        previewUrl = previewUrl.nullIfBlank(),
        description = description,
        blurhash = blurhash,
        width = meta?.original?.width,
        height = meta?.original?.height,
    )
