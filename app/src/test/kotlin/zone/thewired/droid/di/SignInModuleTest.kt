package zone.thewired.droid.di

import zone.thewired.droid.BuildConfig
import zone.thewired.droid.signin.CustomTabsBrowserLauncher
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class SignInModuleTest {
    @Test
    fun `the redirect address uses the application id as its scheme`() {
        assertEquals("${BuildConfig.APPLICATION_ID}://oauth", SignInModule.redirectUri())
    }

    @Test
    fun `opens addresses in a custom tab`() {
        assertIs<CustomTabsBrowserLauncher>(SignInModule.browserLauncher())
    }
}
