package zone.thewired.droid.feature.admin.announcements

import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import zone.thewired.droid.core.protocol.admin.AdminAnnouncement
import zone.thewired.droid.core.testing.AdminSamples
import kotlin.time.Instant

/** What the announcements tests share. */
internal object AnnouncementsFixtures {
    /** An announcement with no times. */
    private val rules = AdminSamples.announcement("3").copy(text = "Rules", startsAt = null)

    /** One announcement for each way of saying when it shows; the second lasts all day. */
    val announcements: List<AdminAnnouncement> =
        listOf(
            AdminSamples.announcement("1"),
            AdminSamples.announcement("2").copy(
                text = "Welcome",
                startsAt = Instant.parse("2026-12-01T00:00:00Z"),
                endsAt = Instant.parse("2026-12-31T00:00:00Z"),
                isAllDay = true,
            ),
            rules,
            rules.copy(id = "4", text = "Sale", endsAt = Instant.parse("2027-01-01T00:00:00Z")),
        )

    /** [shown] as a list that has finished loading. */
    fun loaded(shown: List<AdminAnnouncement>): Flow<PagingData<AdminAnnouncement>> {
        val done = LoadState.NotLoading(endOfPaginationReached = true)
        return flowOf(PagingData.from(shown, sourceLoadStates = LoadStates(done, done, done)))
    }
}
