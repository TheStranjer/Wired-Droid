package zone.thewired.droid.feature.settings.filters

import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.protocol.session.ContentFilter
import zone.thewired.droid.core.protocol.session.FilterKeyword
import kotlin.time.Instant

/** The sample filters the screen and route tests share. */
internal object FilterFixtures {
    /** A time after [politics] expired. */
    val now: Instant = Instant.parse("2026-12-01T00:00:00Z")

    /** A filter that collapses two keywords and never expires. */
    val spoilers =
        ContentFilter(
            id = "12",
            title = "spoilers",
            contexts = setOf(FilterContext.Home, FilterContext.Public),
            action = FilterAction.Warn,
            keywords = listOf(FilterKeyword("31", "finale", true), FilterKeyword("32", "season 3", false)),
            expiresAt = null,
        )

    /** A filter that hid one keyword until it expired. */
    val politics =
        ContentFilter(
            id = "13",
            title = "politics",
            contexts = setOf(FilterContext.Notifications),
            action = FilterAction.Hide,
            keywords = listOf(FilterKeyword("33", "vote", true)),
            expiresAt = Instant.parse("2026-11-01T00:00:00Z"),
        )
}
