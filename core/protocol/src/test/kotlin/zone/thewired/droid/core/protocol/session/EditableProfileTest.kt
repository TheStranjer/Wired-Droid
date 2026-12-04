package zone.thewired.droid.core.protocol.session

import kotlin.test.Test
import kotlin.test.assertNull

class EditableProfileTest {
    @Test
    fun `a bare profile has no posting defaults`() {
        val profile = EditableProfile(displayName = "a", note = "", fields = emptyList())

        assertNull(profile.defaultVisibility)
        assertNull(profile.defaultLanguage)
    }
}
