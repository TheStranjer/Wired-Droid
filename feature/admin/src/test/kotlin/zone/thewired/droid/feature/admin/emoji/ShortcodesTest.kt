package zone.thewired.droid.feature.admin.emoji

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Tests what counts as a shortcode. */
class ShortcodesTest {
    @Test
    fun `letters digits underscores and dashes make a shortcode`() {
        assertTrue(isValidShortcode("blob_cat-2"))
    }

    @Test
    fun `spaces colons and empty text do not`() {
        assertFalse(isValidShortcode("blob cat"))
        assertFalse(isValidShortcode(":blob:"))
        assertFalse(isValidShortcode(""))
    }
}
