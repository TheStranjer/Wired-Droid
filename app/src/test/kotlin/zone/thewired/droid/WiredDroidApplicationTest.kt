package zone.thewired.droid

import android.content.Context
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil3.ImageLoader
import coil3.SingletonImageLoader
import dagger.hilt.android.EntryPointAccessors
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import zone.thewired.droid.di.PushEntryPoint
import zone.thewired.droid.di.ServerRefreshEntryPoint
import zone.thewired.droid.di.SettingsSyncEntryPoint
import zone.thewired.droid.feature.autoscrobble.AutoScrobbleEntryPoint
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
@Config(application = WiredDroidApplication::class)
class WiredDroidApplicationTest {
    @Test
    fun `starts as the hilt application`() {
        assertIs<WiredDroidApplication>(ApplicationProvider.getApplicationContext<Context>())
    }

    @Test
    fun `starting the application starts the settings sync`() {
        val application = ApplicationProvider.getApplicationContext<Context>()
        val sync = EntryPointAccessors.fromApplication(application, SettingsSyncEntryPoint::class.java).settingsSync()
        assertTrue(sync.isStarted)
    }

    @Test
    fun `starting the application starts the server refresh`() {
        val application = ApplicationProvider.getApplicationContext<Context>()
        val refresh =
            EntryPointAccessors.fromApplication(application, ServerRefreshEntryPoint::class.java).serverRefresh()
        assertTrue(refresh.isStarted)
    }

    @Test
    fun `starting the application installs the image loader`() {
        val application = ApplicationProvider.getApplicationContext<Context>()
        assertIs<ImageLoader>(SingletonImageLoader.get(application))
    }

    @Test
    fun `starting the application starts push`() {
        val application = ApplicationProvider.getApplicationContext<Context>()
        val registrar = EntryPointAccessors.fromApplication(application, PushEntryPoint::class.java).pushRegistrar()
        assertTrue(registrar.isStarted)
    }

    @Test
    fun `starting the application starts the auto-scrobble prompts`() {
        val application = ApplicationProvider.getApplicationContext<Context>()
        val prompts =
            EntryPointAccessors.fromApplication(application, AutoScrobbleEntryPoint::class.java).listenPrompts()
        assertTrue(prompts.isStarted)
    }

    @Test
    fun `starting the application watches the app's lifecycle`() {
        val lifecycle = assertIs<LifecycleRegistry>(ProcessLifecycleOwner.get().lifecycle)
        assertTrue(lifecycle.observerCount > 0)
    }
}
