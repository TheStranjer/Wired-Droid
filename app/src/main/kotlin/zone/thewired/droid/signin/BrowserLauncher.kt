package zone.thewired.droid.signin

import android.content.Context

/** Opens a web address in the user's browser. */
fun interface BrowserLauncher {
    /** Opens [url], starting from [context]. */
    fun open(
        context: Context,
        url: String,
    )
}
