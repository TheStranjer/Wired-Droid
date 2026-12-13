package zone.thewired.droid.core.testing.session

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.admin.AdminEmojiPackMetadata
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.MediaUpload
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.AdminSamples
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeAdminEmojiPacksApiTest {
    private val unsupported = Outcome.Failure(SessionError.Unsupported(capability = null))
    private val session = FakeAccountSession(SampleData.accountKey())

    @Test
    fun `admin emoji pack calls are unsupported and recorded by default`() =
        runTest {
            val packs = session.admin.emojiPacks

            assertEquals(unsupported, packs.packs(null))
            assertEquals(unsupported, packs.packs(Cursor("page=2")))
            assertEquals(unsupported, packs.pack("blobs"))
            assertEquals(unsupported, packs.emoji("blobs", null))
            assertEquals(unsupported, packs.emoji("blobs", Cursor("page=2")))
            assertEquals(unsupported, packs.create("blobs"))
            assertEquals(unsupported, packs.updateMetadata("blobs", AdminEmojiPackMetadata()))
            assertEquals(unsupported, packs.delete("blobs"))
            assertEquals(unsupported, packs.reload())
            val file =
                MediaUpload(fileName = "new.png", mimeType = "image/png", description = "", bytes = byteArrayOf(1))
            assertEquals(unsupported, packs.addEmoji("blobs", "new", file))
            assertEquals(unsupported, packs.renameEmoji("blobs", AdminSamples.packEmoji(), "blob2"))
            assertEquals(unsupported, packs.deleteEmoji("blobs", "blob"))
            assertEquals(unsupported, packs.remotePacks("other.example", null))
            assertEquals(unsupported, packs.remotePacks("other.example", Cursor("page=2")))
            assertEquals(unsupported, packs.download("other.example", "blobs", "mine"))
            assertEquals(unsupported, packs.importFromDisk())
            assertEquals(unsupported, packs.uploadArchive("zipped", file))
            assertEquals(
                listOf(
                    "packs null",
                    "packs page=2",
                    "pack blobs",
                    "emoji blobs null",
                    "emoji blobs page=2",
                    "create blobs",
                    "updateMetadata blobs",
                    "delete blobs",
                    "reload",
                    "addEmoji blobs new new.png",
                    "renameEmoji blobs blob blob2",
                    "deleteEmoji blobs blob",
                    "remotePacks other.example null",
                    "remotePacks other.example page=2",
                    "download other.example blobs mine",
                    "importFromDisk",
                    "uploadArchive zipped new.png",
                ),
                packs.calls,
            )
        }
}
