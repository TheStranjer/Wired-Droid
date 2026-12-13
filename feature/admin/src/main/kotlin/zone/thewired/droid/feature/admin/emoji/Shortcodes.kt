package zone.thewired.droid.feature.admin.emoji

/** What a shortcode may be made of, as the emoji API checks it. */
private val SHORTCODE = Regex("[A-Za-z0-9_-]+")

/** Whether [text] is a shortcode the server takes. */
internal fun isValidShortcode(text: String): Boolean = SHORTCODE.matches(text)
