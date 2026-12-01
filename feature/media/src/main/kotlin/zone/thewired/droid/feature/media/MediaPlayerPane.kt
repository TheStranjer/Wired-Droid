package zone.thewired.droid.feature.media

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.ui.PlayerView
import zone.thewired.droid.core.designsystem.component.GlyphButton
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.model.MediaType

/**
 * The page of a video, a looping clip or a sound: the preview with a play button until the button
 * is pressed, then the player with its controls. Nothing plays before that press, and the player
 * only exists while the page is shown. The player comes from [playerFactory].
 */
@Composable
internal fun MediaPlayerPane(
    media: MediaAttachment,
    modifier: Modifier = Modifier,
    playerFactory: PlayerFactory = ExoPlayerFactory,
) {
    var isStarted by remember { mutableStateOf(false) }
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (isStarted) {
            StartedPlayer(media = media, playerFactory = playerFactory)
        } else {
            media.previewUrl?.let { MediaPicture(media = media, url = it) }
            GlyphButton(
                glyph = Glyph.Play,
                label = stringResource(R.string.media_play),
                onClick = { isStarted = true },
            )
        }
    }
}

/** A player of [media], made when this enters the screen and released when it leaves. */
@Composable
private fun StartedPlayer(
    media: MediaAttachment,
    playerFactory: PlayerFactory,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var player by remember { mutableStateOf<Player?>(null) }
    DisposableEffect(media.id) {
        val created = playerFactory.create(context)
        created.start(media)
        player = created
        onDispose {
            player = null
            created.release()
        }
    }
    player?.let { shown ->
        AndroidView(
            factory = { PlayerView(it) },
            modifier = modifier.fillMaxSize(),
            update = { view -> view.player = shown },
            onRelease = { view -> view.player = null },
        )
    }
}

/** Plays [media] from the start; a looping clip repeats without sound. */
private fun Player.start(media: MediaAttachment) {
    setMediaItem(MediaItem.fromUri(media.url))
    if (media.type == MediaType.Gifv) {
        repeatMode = Player.REPEAT_MODE_ONE
        volume = 0f
    }
    prepare()
    play()
}
