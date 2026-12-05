package zone.thewired.droid.feature.compose

import zone.thewired.droid.core.model.MediaType
import zone.thewired.droid.feature.compose.ComposeTestDoubles.attachment
import kotlin.test.Test
import kotlin.test.assertEquals

/** How the files a post already has show in the composer. */
class ComposeEditingTest {
    @Test
    fun `an attached image shows its preview and description`() {
        val media = attachment("m1").copy(previewUrl = "file:///small.png", description = "cat")
        val expected =
            AttachmentState(
                localId = "attached:m1",
                uri = "file:///small.png",
                mimeType = "image/*",
                description = "cat",
                status = AttachmentStatus.Uploaded("m1"),
                sentDescription = "cat",
            )
        assertEquals(expected, media.toAttachment())
    }

    @Test
    fun `an attached image without preview or description shows the file with an empty one`() {
        val media = attachment("m1")
        val shown = media.toAttachment()
        assertEquals(media.url, shown.uri)
        assertEquals("", shown.description)
        assertEquals("", shown.sentDescription)
    }

    @Test
    fun `every kind of file has a broad mime type`() {
        val expected =
            mapOf(
                MediaType.Image to "image/*",
                MediaType.Video to "video/*",
                MediaType.Gifv to "video/*",
                MediaType.Audio to "audio/*",
                MediaType.Unknown to "image/*",
            )
        assertEquals(expected, MediaType.entries.associateWith { it.mimeType() })
    }
}
