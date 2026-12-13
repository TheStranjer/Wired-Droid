package zone.thewired.droid.protocol.activitypub.admin.pleroma

import zone.thewired.droid.core.protocol.admin.AdminAnnouncementDraft
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class AnnouncementMappingTest {
    @Test
    fun `a missing publish time reads as the epoch`() {
        assertEquals(Instant.fromEpochSeconds(0), AnnouncementEntity(id = "1").toAnnouncement().publishedAt)
    }

    @Test
    fun `a draft without times sends nulls`() {
        assertEquals(
            """{"content":"x","starts_at":null,"ends_at":null,"all_day":false}""",
            AdminAnnouncementDraft("x").toJson().toString(),
        )
    }

    @Test
    fun `a draft with an end sends it in utc`() {
        val draft = AdminAnnouncementDraft(text = "x", endsAt = Instant.parse("2026-12-31T00:00:00Z"), isAllDay = true)

        assertEquals(
            """{"content":"x","starts_at":null,"ends_at":"2026-12-31T00:00:00Z","all_day":true}""",
            draft.toJson().toString(),
        )
    }
}
