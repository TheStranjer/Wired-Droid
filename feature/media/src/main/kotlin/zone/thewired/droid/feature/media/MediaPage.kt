package zone.thewired.droid.feature.media

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.model.MediaType

/** The types that a player shows: videos, looping clips and sounds. */
private val PLAYABLE_TYPES = setOf(MediaType.Video, MediaType.Gifv, MediaType.Audio)

/**
 * One page of the viewer: a zoomable picture for an image, a player for a video, a looping clip or a
 * sound, and a note with a link out for anything else (the unknown type). Players come from [playerFactory].
 * A long press on the picture of an image runs [onLongPress]; players keep their own touch handling.
 */
@Composable
internal fun MediaPage(
    media: MediaAttachment,
    modifier: Modifier = Modifier,
    playerFactory: PlayerFactory = ExoPlayerFactory,
    onLongPress: () -> Unit = {},
) {
    when {
        media.type == MediaType.Image -> {
            MediaPicture(media = media, url = media.url, modifier = modifier, onLongPress = onLongPress)
        }

        media.type in PLAYABLE_TYPES -> {
            MediaPlayerPane(media = media, modifier = modifier, playerFactory = playerFactory)
        }

        else -> {
            UnsupportedMedia(media = media, modifier = modifier)
        }
    }
}
