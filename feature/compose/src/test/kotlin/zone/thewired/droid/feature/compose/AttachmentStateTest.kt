package zone.thewired.droid.feature.compose

import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AttachmentStateTest {
    private fun attachment(status: AttachmentStatus) =
        AttachmentState(
            localId = "media-1",
            uri = "content://media/1",
            mimeType = "image/png",
            description = "a cat",
            status = status,
        )

    @Test
    fun `a file has the id the server gave it once the server has it`() {
        assertNull(attachment(AttachmentStatus.Uploading).mediaId)
        assertEquals("p", attachment(AttachmentStatus.Processing("p")).mediaId)
        assertEquals("u", attachment(AttachmentStatus.Uploaded("u")).mediaId)
        assertNull(attachment(AttachmentStatus.Failed(SessionError.NotFound)).mediaId)
    }

    @Test
    fun `a description is changed only when the server has the file and another text`() {
        assertFalse(attachment(AttachmentStatus.Uploading).isDescriptionChanged)
        assertTrue(attachment(AttachmentStatus.Uploaded("u")).isDescriptionChanged)
        assertFalse(attachment(AttachmentStatus.Uploaded("u")).copy(sentDescription = "a cat").isDescriptionChanged)
    }
}
