package zone.thewired.droid.protocol.activitypub

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BackendFamilyTest {
    @Test
    fun `identifies every supported software name, ignoring case`() {
        assertEquals(BackendFamily.Wired, BackendFamily.identify("Wired"))
        assertEquals(BackendFamily.Pleroma, BackendFamily.identify("pleroma"))
        assertEquals(BackendFamily.Akkoma, BackendFamily.identify("akkoma"))
        listOf(
            "mastodon",
            "hometown",
            "glitchsoc",
        ).forEach { assertEquals(BackendFamily.Mastodon, BackendFamily.identify(it)) }
    }

    @Test
    fun `anything else is unsupported`() {
        listOf("misskey", "gotosocial", "").forEach { assertNull(BackendFamily.identify(it), it) }
    }

    @Test
    fun `minimum versions match decision 6`() {
        assertEquals(
            listOf("1.0.0", "2.6.0", "3.10.0", "4.2.0"),
            BackendFamily.entries.map { it.minimumVersion.toString() },
        )
    }
}
