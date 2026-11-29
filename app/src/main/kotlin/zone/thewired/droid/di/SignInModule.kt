package zone.thewired.droid.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import zone.thewired.droid.BuildConfig
import zone.thewired.droid.core.data.signin.RedirectUri
import zone.thewired.droid.signin.BrowserLauncher
import zone.thewired.droid.signin.CustomTabsBrowserLauncher

/** Provides what the sign-in needs from the app: the address the browser returns to, and the browser. */
@Module
@InstallIn(SingletonComponent::class)
object SignInModule {
    /**
     * The address the browser returns to after a sign-in. The scheme is the application id, so debug
     * and release builds, which have different ids, never answer each other's redirects.
     */
    @Provides
    @RedirectUri
    fun redirectUri(): String = "${BuildConfig.APPLICATION_ID}://oauth"

    /** Opens the sign-in page in a Custom Tab. */
    @Provides
    fun browserLauncher(): BrowserLauncher = CustomTabsBrowserLauncher()
}
