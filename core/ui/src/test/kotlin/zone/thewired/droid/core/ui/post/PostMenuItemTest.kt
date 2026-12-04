package zone.thewired.droid.core.ui.post

import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals

class PostMenuItemTest {
    @Test
    fun `a post with an address offers copy, share and browser`() {
        assertEquals(
            listOf(PostMenuItem.CopyLink, PostMenuItem.Share, PostMenuItem.OpenInBrowser),
            postMenuItems(SampleData.post("1")),
        )
    }

    @Test
    fun `a post without an address offers nothing`() {
        assertEquals(emptyList(), postMenuItems(SampleData.post("1").copy(url = null)))
    }
}
