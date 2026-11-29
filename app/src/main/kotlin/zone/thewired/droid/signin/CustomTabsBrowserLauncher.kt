package zone.thewired.droid.signin

import android.content.Context
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.net.toUri

/** Opens addresses in a Custom Tab, so the sign-in stays inside the app's task (decision 7). */
class CustomTabsBrowserLauncher : BrowserLauncher {
    override fun open(
        context: Context,
        url: String,
    ) {
        CustomTabsIntent
            .Builder()
            .setShowTitle(true)
            .build()
            .launchUrl(context, url.toUri())
    }
}
