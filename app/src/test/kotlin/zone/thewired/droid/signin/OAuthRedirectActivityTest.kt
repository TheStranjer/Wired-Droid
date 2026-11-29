package zone.thewired.droid.signin

import android.content.Context
import android.content.Intent
import android.os.Looper
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.android.testing.UninstallModules
import dagger.hilt.components.SingletonComponent
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import zone.thewired.droid.MainActivity
import zone.thewired.droid.core.data.signin.SignInCoordinator
import zone.thewired.droid.core.data.signin.SignInCoordinatorModule
import javax.inject.Singleton
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@HiltAndroidTest
@UninstallModules(SignInCoordinatorModule::class)
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class OAuthRedirectActivityTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    private val redirect = Intent(Intent.ACTION_VIEW, "zone.thewired.droid://oauth?code=c".toUri())

    /** The activity as the system builds it for [intent]. */
    private fun build(intent: Intent): ActivityController<OAuthRedirectActivity> =
        Robolectric.buildActivity(OAuthRedirectActivity::class.java, intent)

    /** An intent for the activity that carries no address. */
    private fun bare(): Intent =
        Intent(ApplicationProvider.getApplicationContext<Context>(), OAuthRedirectActivity::class.java)

    @Test
    fun `finishes and starts the main screen when the browser returns`() {
        val controller = build(redirect).create()
        shadowOf(Looper.getMainLooper()).idle()
        val started = shadowOf(controller.get()).nextStartedActivity
        assertNotNull(started)
        assertEquals(MainActivity::class.java.name, started.component?.className)
        assertEquals(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP, started.flags)
        assertTrue(controller.get().isFinishing)
    }

    @Test
    fun `an intent without an address just opens the main screen`() {
        val activity = build(bare()).create().get()
        assertEquals(MainActivity::class.java.name, shadowOf(activity).nextStartedActivity.component?.className)
        assertTrue(activity.isFinishing)
    }

    @Test
    fun `a new intent is handled like the first`() {
        val controller = build(bare()).create()
        val activity = controller.get()
        assertNotNull(shadowOf(activity).nextStartedActivity)
        controller.newIntent(redirect)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(MainActivity::class.java.name, shadowOf(activity).nextStartedActivity.component?.className)
        assertNull(shadowOf(activity).nextStartedActivity)
    }

    /** Replaces the coordinator with one that has nothing pending, so no real storage is touched. */
    @Module
    @InstallIn(SingletonComponent::class)
    object CoordinatorModule {
        @Provides
        @Singleton
        fun coordinator(): SignInCoordinator = SignInTestDoubles.coordinator(hasPending = false)
    }
}
