package zone.thewired.droid.protocol.activitypub.admin

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.admin.AdminEmojiPackMetadata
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
}
