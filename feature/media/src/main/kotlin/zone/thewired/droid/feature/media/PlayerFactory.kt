package zone.thewired.droid.feature.media

import android.content.Context
import androidx.media3.common.Player

/** Builds the player of one video or audio page; tests pass a fake instead of a real ExoPlayer. */
internal fun interface PlayerFactory {
    /** A new player that plays in [context]; the caller releases it. */
    fun create(context: Context): Player
}
