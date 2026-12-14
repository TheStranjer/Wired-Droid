package zone.thewired.droid.core.testing

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.admin.AdminAnnouncementDraft
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

/** The admin areas of the fake session, and the admin samples. */
class FakeAccountSessionAdminTest {
    private val unsupported = Outcome.Failure(SessionError.Unsupported(capability = null))
    private val session = FakeAccountSession(SampleData.accountKey())

    @Test
    fun `admin post calls are unsupported and recorded by default`() =
        runTest {
            assertEquals(unsupported, session.admin.posts.setSensitive("50", true))
            assertEquals(unsupported, session.admin.posts.setVisibility("50", Visibility.Unlisted))
            assertEquals(unsupported, session.admin.posts.delete("50"))
            assertEquals(
                listOf("setSensitive 50 true", "setVisibility 50 Unlisted", "delete 50"),
                session.admin.posts.calls,
            )
        }

    @Test
    fun `admin announcement calls are unsupported and recorded by default`() =
        runTest {
            val announcements = session.admin.announcements
            val draft = AdminAnnouncementDraft("Maintenance")

            assertEquals(unsupported, announcements.announcements(null))
            assertEquals(unsupported, announcements.announcements(Cursor("offset=20")))
            assertEquals(unsupported, announcements.announcement("1"))
            assertEquals(unsupported, announcements.create(draft))
            assertEquals(unsupported, announcements.update("1", draft))
            assertEquals(unsupported, announcements.delete("1"))
            assertEquals(
                listOf(
                    "announcements null",
                    "announcements offset=20",
                    "announcement 1",
                    "create Maintenance",
                    "update 1 Maintenance",
                    "delete 1",
                ),
                announcements.calls,
            )
            assertEquals("Maintenance tonight", AdminSamples.announcement().text)
        }

    @Test
    fun `admin frontend calls are unsupported and recorded by default`() =
        runTest {
            val frontends = session.admin.frontends

            assertEquals(unsupported, frontends.frontends())
            assertEquals(unsupported, frontends.install("admin-fe", null))
            assertEquals(unsupported, frontends.install("admin-fe", "develop"))
            assertEquals(unsupported, frontends.makePrimary("pleroma-fe", "stable"))
            assertEquals(
                listOf(
                    "frontends",
                    "install admin-fe default",
                    "install admin-fe develop",
                    "makePrimary pleroma-fe stable",
                ),
                frontends.calls,
            )
            assertEquals(listOf("stable"), AdminSamples.frontend().installedRefs)
            assertTrue(AdminSamples.frontend(isInstalled = false).installedRefs.isEmpty())
        }

    @Test
    fun `admin relay calls are unsupported and recorded by default`() =
        runTest {
            val relays = session.admin.relays

            assertEquals(unsupported, relays.relays())
            assertEquals(unsupported, relays.follow("relay.example"))
            assertEquals(unsupported, relays.unfollow("https://relay.example/actor", true))
            assertEquals(
                listOf("relays", "follow relay.example", "unfollow https://relay.example/actor true"),
                relays.calls,
            )
            assertTrue(AdminSamples.relay().isFollowedBack)
        }

    @Test
    fun `admin stats calls are unsupported and recorded by default`() =
        runTest {
            val stats = session.admin.stats
            val since = Instant.parse("2026-11-12T00:00:00Z")
            val until = Instant.parse("2026-12-12T00:00:00Z")

            assertEquals(unsupported, stats.stats(since, until))
            assertEquals(listOf("stats 2026-11-12T00:00:00Z 2026-12-12T00:00:00Z"), stats.calls)
            assertEquals(listOf(120L, 4L, 23L), AdminSamples.stats().map { it.value })
        }

    @Test
    fun `admin moderation log calls are unsupported and recorded by default`() =
        runTest {
            val log = session.admin.moderationLog

            assertEquals(unsupported, log.entries(null, null))
            assertEquals(unsupported, log.entries("spammer", Cursor("page=2")))
            assertEquals(listOf("entries null null", "entries spammer page=2"), log.calls)
            assertEquals("7", AdminSamples.logEntry("7").id)
            assertEquals(Instant.parse("2025-12-12T12:00:00Z"), AdminSamples.logEntry().time)
        }

    @Test
    fun `the connected status answers what the test set and records the call`() =
        runTest {
            val connected = session.admin.connected
            assertEquals(unsupported, connected.status())
            val answer = Outcome.Success(AdminSamples.connectedStatus())
            connected.status = { answer }

            assertEquals(answer, connected.status())
            assertEquals(listOf("status", "status"), connected.calls)
        }

    @Test
    fun `admin samples describe a shared pack and its emoji`() {
        assertTrue(AdminSamples.emojiPack().metadata.isShared)
        assertTrue(AdminSamples.packEmoji("x").url.endsWith("/emoji/blobs/x.png"))
        assertEquals("blob", AdminSamples.packEmoji().shortcode)
    }
}
