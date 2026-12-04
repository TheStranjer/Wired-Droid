package zone.thewired.droid.shell

import android.app.Application
import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Tests reading the link another app shares. */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class SharedLinkTest {
    @Test
    fun `finds the first link in shared text`() {
        assertEquals("https://youtu.be/dQw4w9WgXcQ", firstLink("https://youtu.be/dQw4w9WgXcQ"))
        assertEquals(
            "https://open.spotify.com/track/x?si=1",
            firstLink("Duvet by bôa https://open.spotify.com/track/x?si=1 via app"),
        )
        assertEquals(
            "https://c418.bandcamp.com/track/sweden",
            firstLink("listen: https://c418.bandcamp.com/track/sweden."),
        )
    }

    @Test
    fun `finds nothing without a link`() {
        assertNull(firstLink("no links"))
        assertNull(firstLink(null))
        assertNull(firstLink(""))
    }

    @Test
    fun `reads a shared text intent`() {
        val intent = share("text/plain").putExtra(Intent.EXTRA_TEXT, "https://youtu.be/dQw4w9WgXcQ")
        assertEquals("https://youtu.be/dQw4w9WgXcQ", intent.sharedLink())
    }

    @Test
    fun `ignores other intents`() {
        assertNull(Intent(Intent.ACTION_MAIN).sharedLink())
        assertNull(share("image/png").putExtra(Intent.EXTRA_TEXT, "https://youtu.be/dQw4w9WgXcQ").sharedLink())
        assertNull(share("text/plain").sharedLink())
        assertNull(Intent(Intent.ACTION_SEND).sharedLink())
    }

    /** A share of content of this MIME [type], with nothing in it yet. */
    private fun share(type: String): Intent = Intent(Intent.ACTION_SEND).setType(type)
}
