package zone.thewired.droid.protocol.activitypub.admin

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.admin.AdminEmojiPackMetadata
import zone.thewired.droid.core.protocol.session.MediaUpload
import zone.thewired.droid.core.testing.AdminSamples
import zone.thewired.droid.protocol.activitypub.session.UNSUPPORTED
import kotlin.test.Test
import kotlin.test.assertEquals

class UnsupportedAdminEmojiPacksTest {
    @Test
    fun `every member answers unsupported`() =
        runTest {
            assertEquals(UNSUPPORTED, UnsupportedAdminEmojiPacks.packs(null))
            assertEquals(UNSUPPORTED, UnsupportedAdminEmojiPacks.pack("blobs"))
            assertEquals(UNSUPPORTED, UnsupportedAdminEmojiPacks.emoji("blobs", null))
            assertEquals(UNSUPPORTED, UnsupportedAdminEmojiPacks.create("blobs"))
            assertEquals(UNSUPPORTED, UnsupportedAdminEmojiPacks.updateMetadata("blobs", AdminEmojiPackMetadata()))
            assertEquals(UNSUPPORTED, UnsupportedAdminEmojiPacks.delete("blobs"))
            assertEquals(UNSUPPORTED, UnsupportedAdminEmojiPacks.reload())
        }

    @Test
    fun `every single emoji and import member answers unsupported`() =
        runTest {
            val emoji = AdminSamples.packEmoji()
            val file =
                MediaUpload(fileName = "new.png", mimeType = "image/png", description = "", bytes = byteArrayOf(1))

            assertEquals(UNSUPPORTED, UnsupportedAdminEmojiPacks.addEmoji("blobs", "new", file))
            assertEquals(UNSUPPORTED, UnsupportedAdminEmojiPacks.renameEmoji("blobs", emoji, "blob2"))
            assertEquals(UNSUPPORTED, UnsupportedAdminEmojiPacks.deleteEmoji("blobs", "blob"))
            assertEquals(UNSUPPORTED, UnsupportedAdminEmojiPacks.remotePacks("other.example", null))
            assertEquals(UNSUPPORTED, UnsupportedAdminEmojiPacks.download("other.example", "blobs", ""))
            assertEquals(UNSUPPORTED, UnsupportedAdminEmojiPacks.importFromDisk())
            assertEquals(UNSUPPORTED, UnsupportedAdminEmojiPacks.uploadArchive("zipped", file))
        }
}
