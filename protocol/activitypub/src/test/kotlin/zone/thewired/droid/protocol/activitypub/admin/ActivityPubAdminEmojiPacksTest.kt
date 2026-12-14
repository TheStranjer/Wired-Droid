package zone.thewired.droid.protocol.activitypub.admin

import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.protocol.admin.AdminAnnouncementsApi
import zone.thewired.droid.core.protocol.admin.AdminConfigApi
import zone.thewired.droid.core.protocol.admin.AdminConnectedApi
import zone.thewired.droid.core.protocol.admin.AdminEmojiPackMetadata
import zone.thewired.droid.core.protocol.admin.AdminEmojiPacksApi
import zone.thewired.droid.core.protocol.admin.AdminFrontendsApi
import zone.thewired.droid.core.protocol.admin.AdminModerationLogApi
import zone.thewired.droid.core.protocol.admin.AdminPostsApi
import zone.thewired.droid.core.protocol.admin.AdminRelaysApi
import zone.thewired.droid.core.protocol.admin.AdminReportsApi
import zone.thewired.droid.core.protocol.admin.AdminStatsApi
import zone.thewired.droid.core.protocol.admin.AdminUsersApi
import zone.thewired.droid.core.protocol.admin.StaffRole
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.MediaUpload
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.AdminSamples
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.session.FakeAdminApi
import zone.thewired.droid.core.testing.session.FakeAdminEmojiPacksApi
import zone.thewired.droid.protocol.activitypub.BackendFamily
import kotlin.test.Test
import kotlin.test.assertEquals

class ActivityPubAdminEmojiPacksTest {
    /** Prints the breadcrumbs when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** A family admin API with the recording [emojiPacks] API. */
    private class EmojiFamily(
        override val emojiPacks: AdminEmojiPacksApi,
    ) : FamilyAdmin {
        /** Stands in for the areas these tests leave alone. */
        private val others = FakeAdminApi()

        override val reports: AdminReportsApi = others.reports

        override val users: AdminUsersApi = others.users

        override val posts: AdminPostsApi = others.posts

        override val config: AdminConfigApi = others.config

        override val announcements: AdminAnnouncementsApi = others.announcements

        override val frontends: AdminFrontendsApi = others.frontends

        override val relays: AdminRelaysApi = others.relays

        override val stats: AdminStatsApi = others.stats

        override val moderationLog: AdminModerationLogApi = others.moderationLog

        override val connected: AdminConnectedApi = others.connected

        override suspend fun role() = Outcome.Success(StaffRole.ALL)
    }

    /** The family's emoji packs. */
    private val family = FakeAdminEmojiPacksApi()

    /** The session's emoji packs, on a server of the Pleroma family. */
    private val packs =
        ActivityPubAdmin(
            AdminFamilies(
                lookup = { Outcome.Success(BackendFamily.Pleroma) },
                build = { EmojiFamily(family) },
                log = diagnostics.log,
            ),
        ).emojiPacks

    @Test
    fun `every call goes to the family's emoji packs with its arguments`() =
        runTest {
            val cursor = Cursor("page=2")
            val pack = Outcome.Success(AdminSamples.emojiPack())
            val packPage = Outcome.Success(Page(listOf(AdminSamples.emojiPack()), null, null))
            val emojiPage = Outcome.Success(Page(listOf(AdminSamples.packEmoji()), null, null))
            val metadata = AdminEmojiPackMetadata(description = "Blobs")
            val done = Outcome.Success(Unit)
            var sent: AdminEmojiPackMetadata? = null
            family.packs = { packPage }
            family.pack = { pack }
            family.emoji = { _, _ -> emojiPage }
            family.create = { done }
            family.updateMetadata = { _, given ->
                sent = given
                Outcome.Success(given)
            }
            family.delete = { done }
            family.reload = { done }

            assertEquals(packPage, packs.packs(cursor))
            assertEquals(pack, packs.pack("blobs"))
            assertEquals(emojiPage, packs.emoji("blobs", cursor))
            assertEquals(done, packs.create("new"))
            assertEquals(Outcome.Success(metadata), packs.updateMetadata("blobs", metadata))
            assertEquals(done, packs.delete("old"))
            assertEquals(done, packs.reload())
            assertEquals(metadata, sent)
            assertEquals(
                listOf(
                    "packs page=2",
                    "pack blobs",
                    "emoji blobs page=2",
                    "create new",
                    "updateMetadata blobs",
                    "delete old",
                    "reload",
                ),
                family.calls,
            )
        }

    @Test
    fun `every single emoji and import call goes to the family's emoji packs with its arguments`() =
        runTest {
            val emoji = AdminSamples.packEmoji()
            val file =
                MediaUpload(fileName = "new.png", mimeType = "image/png", description = "", bytes = byteArrayOf(1))
            val packPage = Outcome.Success(Page(listOf(AdminSamples.emojiPack()), null, null))
            val names = Outcome.Success(listOf("blobs"))
            val done = Outcome.Success(Unit)
            val sent = mutableListOf<Any>()
            family.addEmoji = { _, _, given ->
                sent += given
                done
            }
            family.renameEmoji = { _, given, _ ->
                sent += given
                done
            }
            family.deleteEmoji = { _, _ -> done }
            family.remotePacks = { _, _ -> packPage }
            family.download = { _, _, _ -> done }
            family.importFromDisk = { names }
            family.uploadArchive = { _, given ->
                sent += given
                done
            }

            assertEquals(done, packs.addEmoji("blobs", "new", file))
            assertEquals(done, packs.renameEmoji("blobs", emoji, "blob2"))
            assertEquals(done, packs.deleteEmoji("blobs", "blob"))
            assertEquals(packPage, packs.remotePacks("other.example", Cursor("page=2")))
            assertEquals(done, packs.download("other.example", "blobs", "mine"))
            assertEquals(names, packs.importFromDisk())
            assertEquals(done, packs.uploadArchive("zipped", file))
            assertEquals(listOf(file, emoji, file), sent)
            assertEquals(
                listOf(
                    "addEmoji blobs new new.png",
                    "renameEmoji blobs blob blob2",
                    "deleteEmoji blobs blob",
                    "remotePacks other.example page=2",
                    "download other.example blobs mine",
                    "importFromDisk",
                    "uploadArchive zipped new.png",
                ),
                family.calls,
            )
        }
}
