package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.model.PostFilter
import zone.thewired.droid.core.protocol.session.ContentFilter
import zone.thewired.droid.core.protocol.session.FilterKeyword
import zone.thewired.droid.protocol.activitypub.api.entity.FilterEntity
import zone.thewired.droid.protocol.activitypub.api.entity.FilterKeywordEntity
import zone.thewired.droid.protocol.activitypub.api.entity.FilterResultEntity
import zone.thewired.droid.protocol.activitypub.api.entity.LegacyFilterEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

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

    @Test
    fun `maps a filter with its keywords and expiry`() {
        val entity =
            FilterEntity(
                id = "1",
                title = "t",
                context = listOf("thread", "nope"),
                filterAction = "hide",
                keywords = listOf(FilterKeywordEntity(id = "2", keyword = "k", isWholeWord = false)),
                expiresAt = "2027-01-01T00:00:00.000Z",
            )
        val expected =
            ContentFilter(
                id = "1",
                title = "t",
                contexts = setOf(FilterContext.Thread),
                action = FilterAction.Hide,
                keywords = listOf(FilterKeyword("2", "k", false)),
                expiresAt = Instant.parse("2027-01-01T00:00:00Z"),
            )
        assertEquals(expected, entity.toContentFilter())
    }

    @Test
    fun `maps an irreversible v1 filter to a hiding one`() {
        val entity =
            LegacyFilterEntity(id = "1", phrase = "p", context = listOf("home", "nope"), isIrreversible = true)
        val expected =
            ContentFilter(
                id = "1",
                title = "p",
                contexts = setOf(FilterContext.Home),
                action = FilterAction.Hide,
                keywords = listOf(FilterKeyword("1", "p", true)),
                expiresAt = null,
            )
        assertEquals(expected, entity.toContentFilter())
    }

    @Test
    fun `maps a reversible v1 filter to a warning one`() {
        val entity = LegacyFilterEntity(id = "1", phrase = "p", isIrreversible = false)
        assertEquals(FilterAction.Warn, entity.toContentFilter().action)
    }

    @Test
    fun `writes contexts and actions in lowercase`() {
        assertEquals(
            listOf("home", "notifications", "public", "thread", "account"),
            FilterContext.entries.map { it.toWire() },
        )
        assertEquals(listOf("warn", "hide"), FilterAction.entries.map { it.toWire() })
    }
}
