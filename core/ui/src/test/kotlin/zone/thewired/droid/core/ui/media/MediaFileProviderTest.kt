package zone.thewired.droid.core.ui.media

import android.app.Application
import android.content.pm.ProviderInfo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import kotlin.test.Test
import kotlin.test.assertFailsWith

/** The authority the provider is attached under in the test. */
private const val AUTHORITY = "zone.thewired.droid.test.media"

/** Tests that the media provider is set up as a provider that is kept private to the app. */
@RunWith(AndroidJUnit4::class)
class MediaFileProviderTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()

    private fun info(isExported: Boolean) =
        ProviderInfo().apply {
            authority = AUTHORITY
            exported = isExported
            grantUriPermissions = true
        }

    @Test
    fun `accepts a provider that is not exported`() {
        MediaFileProvider().attachInfo(context, info(isExported = false))
    }

    @Test
    fun `refuses an exported provider`() {
        assertFailsWith<SecurityException> { MediaFileProvider().attachInfo(context, info(isExported = true)) }
    }
}
