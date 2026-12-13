package zone.thewired.droid.feature.admin.emoji

import androidx.compose.foundation.text.input.TextFieldState

/** The text fields of the emoji pack screen, owned by its view model. */
public data class EmojiPackFields(
    /** The description. */
    val description: TextFieldState,
    /** The license. */
    val license: TextFieldState,
    /** The homepage. */
    val homepage: TextFieldState,
    /** The fallback archive address. */
    val fallbackSource: TextFieldState,
    /** The shortcode for the next emoji. */
    val newShortcode: TextFieldState,
)
