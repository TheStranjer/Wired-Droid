package zone.thewired.droid.feature.admin.emoji

import androidx.annotation.StringRes
import zone.thewired.droid.feature.admin.R

/** The sentence that says what the app found wrong. */
@StringRes
internal fun EmojiPackProblem.messageRes(): Int =
    when (this) {
        EmojiPackProblem.UnreadableFile -> R.string.admin_emoji_unreadable
        EmojiPackProblem.BadShortcode -> R.string.admin_emoji_bad_shortcode
    }
