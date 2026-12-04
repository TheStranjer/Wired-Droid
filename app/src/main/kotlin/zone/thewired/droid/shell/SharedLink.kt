package zone.thewired.droid.shell

import android.content.Intent

/** A web address in shared text. */
private val LINK = Regex("""https?://[^\s<>"]+""")

/** Punctuation that ends a sentence rather than the address it follows. */
private const val TRAILING = ".,!?)"

/** The first web address in [text], without trailing punctuation; null when there is none. */
internal fun firstLink(text: String?): String? =
    LINK.find(text.orEmpty())?.run { value.trimEnd { char -> char in TRAILING } }

/** The link another app shared with this intent as plain text, or null when the intent is not such a share. */
internal fun Intent.sharedLink(): String? {
    if (action != Intent.ACTION_SEND || type?.startsWith("text/") != true) return null
    return firstLink(getStringExtra(Intent.EXTRA_TEXT))
}
