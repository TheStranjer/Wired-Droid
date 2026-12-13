package zone.thewired.droid.protocol.activitypub.admin

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.admin.AdminAnnouncementDraft
import zone.thewired.droid.protocol.activitypub.session.UNSUPPORTED
import kotlin.test.Test
import kotlin.test.assertEquals

class UnsupportedAdminAnnouncementsTest {
    @Test
    fun `every member answers unsupported`() =
        runTest {
            val draft = AdminAnnouncementDraft("x")

            assertEquals(UNSUPPORTED, UnsupportedAdminAnnouncements.announcements(null))
            assertEquals(UNSUPPORTED, UnsupportedAdminAnnouncements.announcement("1"))
            assertEquals(UNSUPPORTED, UnsupportedAdminAnnouncements.create(draft))
            assertEquals(UNSUPPORTED, UnsupportedAdminAnnouncements.update("1", draft))
            assertEquals(UNSUPPORTED, UnsupportedAdminAnnouncements.delete("1"))
        }
}
