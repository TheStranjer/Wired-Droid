package zone.thewired.droid.core.data.paging

import androidx.paging.testing.asSnapshot
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import kotlin.test.Test
import kotlin.test.assertEquals

class PagerFactoryTest {
    @Test
    fun `builds a pager that serves the loaded items`() =
        runTest {
            val pager = sessionPager(pageSize = 5) { _ -> Outcome.Success(Page(listOf("a", "b"), null, null)) }
            assertEquals(listOf("a", "b"), pager.flow.asSnapshot())
        }

    @Test
    fun `uses the default page size`() =
        runTest {
            val pager = sessionPager { _ -> Outcome.Success(Page(listOf("a"), null, null)) }
            assertEquals(listOf("a"), pager.flow.asSnapshot())
        }
}
