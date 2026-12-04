package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.model.MediaType
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MediaProcessingTest {
    private fun attachment(url: String): MediaAttachment =
        MediaAttachment(
            id = "1",
            type = MediaType.Image,
            url = url,
            previewUrl = null,
            description = null,
            blurhash = null,
            width = null,
            height = null,
        )

    @Test
    fun `a file with a url is processed`() {
        assertTrue(attachment("https://example.social/media/cat.png").isProcessed)
    }

    @Test
    fun `a file without a url is not`() {
        assertFalse(attachment("").isProcessed)
    }
}
