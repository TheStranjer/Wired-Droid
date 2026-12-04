package zone.thewired.droid.feature.scrobble

import androidx.compose.foundation.text.input.TextFieldState

/** The text fields of the scrobble form, bundled so the screen can edit them directly. */
internal data class ScrobbleFields(
    /** The link to what is playing. */
    val link: TextFieldState,
    /** The title of the track. */
    val title: TextFieldState,
    /** Who made the track. */
    val artist: TextFieldState,
    /** The album the track is on. */
    val album: TextFieldState,
    /** How long the track is. */
    val length: TextFieldState,
)
