package zone.thewired.droid.feature.media

import android.content.Context
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

/** The factory the app uses: a plain ExoPlayer. */
internal object ExoPlayerFactory : PlayerFactory {
    override fun create(context: Context): Player = ExoPlayer.Builder(context).build()
}
