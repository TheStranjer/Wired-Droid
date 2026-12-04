package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.model.PostFilter
import zone.thewired.droid.protocol.activitypub.api.entity.FilterEntity
import zone.thewired.droid.protocol.activitypub.api.entity.FilterResultEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FilterMappingTest {
    @Test
    fun `maps every known context ignoring case`() {
        assertEquals(FilterContext.Home, "home".toFilterContext())
        assertEquals(FilterContext.Notifications, "NOTIFICATIONS".toFilterContext())
        assertEquals(FilterContext.Public, "public".toFilterContext())
        assertEquals(FilterContext.Thread, "thread".toFilterContext())
        assertEquals(FilterContext.Account, "account".toFilterContext())
        assertNull("somewhere".toFilterContext())
    }

    @Test
    fun `maps hide to hide and everything else to warn`() {
        assertEquals(FilterAction.Hide, "hide".toFilterAction())
        assertEquals(FilterAction.Hide, "HIDE".toFilterAction())
        assertEquals(FilterAction.Warn, "warn".toFilterAction())
        assertEquals(FilterAction.Warn, "blur".toFilterAction())
        assertEquals(FilterAction.Warn, "".toFilterAction())
    }

    @Test
    fun `drops unknown contexts`() {
        val entity = FilterEntity(id = "1", title = "t", context = listOf("home", "nope"), filterAction = "hide")
        val expected =
            PostFilter(id = "1", title = "t", action = FilterAction.Hide, contexts = setOf(FilterContext.Home))
        assertEquals(expected, entity.toPostFilter())
    }

    @Test
    fun `results without a filter are skipped and duplicates kept once`() {
        val result = FilterResultEntity(FilterEntity(id = "1", title = "a"))
        val results = listOf(result, FilterResultEntity(null), result)
        val expected = PostFilter(id = "1", title = "a", action = FilterAction.Warn, contexts = emptySet())
        assertEquals(listOf(expected), results.toPostFilters())
    }
}
