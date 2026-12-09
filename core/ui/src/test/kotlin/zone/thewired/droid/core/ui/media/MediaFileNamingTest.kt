package zone.thewired.droid.core.ui.media

import android.os.Environment
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.model.MediaType
import kotlin.test.Test
import kotlin.test.assertEquals

/** Tests the names, folders and MIME types of saved media. */
@RunWith(AndroidJUnit4::class)
class MediaFileNamingTest {
    private fun media(
        url: String,
        type: MediaType = MediaType.Image,
    ) = MediaAttachment(
        id = "id9",
        type = type,
        url = url,
        previewUrl = null,
        description = null,
        blurhash = null,
        width = null,
        height = null,
    )

    @Test
    fun `takes the last path segment without the query`() {
        assertEquals("ab12.png", mediaFileName(media("https://x.test/media/ab12.png?x=1")))
    }

    @Test
    fun `drops the fragment`() {
        assertEquals("ab12.png", mediaFileName(media("https://x.test/media/ab12.png#top")))
    }

    @Test
    fun `falls back to the id when the address ends in a slash`() {
        assertEquals("id9.jpg", mediaFileName(media("https://x.test/media/")))
    }

    @Test
    fun `falls back to the id when the segment has no dot`() {
        assertEquals("id9.mp4", mediaFileName(media("https://x.test/media/clip", MediaType.Video)))
    }

    @Test
    fun `falls back to the id when the segment is only dots`() {
        assertEquals("id9.mp4", mediaFileName(media("https://x.test/media/..", MediaType.Gifv)))
    }

    @Test
    fun `falls back with an extension for each type`() {
        assertEquals("id9.mp3", mediaFileName(media("https://x.test/", MediaType.Audio)))
        assertEquals("id9.bin", mediaFileName(media("https://x.test/", MediaType.Unknown)))
    }

    @Test
    fun `replaces characters a file name may not hold`() {
        assertEquals("my_photo_1__20x.png", mediaFileName(media("https://x.test/my photo(1)%20x.png")))
    }

    @Test
    fun `caps a long name and keeps its extension`() {
        val name = mediaFileName(media("https://x.test/${"a".repeat(300)}.png"))
        assertEquals(100, name.length)
        assertEquals("a".repeat(96) + ".png", name)
    }

    @Test
    fun `caps a long extension too`() {
        val name = mediaFileName(media("https://x.test/a.${"b".repeat(300)}"))
        assertEquals("a." + "b".repeat(10), name)
    }

    @Test
    fun `names the folder of each type`() {
        assertEquals(Environment.DIRECTORY_PICTURES, mediaFolder(MediaType.Image))
        assertEquals(Environment.DIRECTORY_MOVIES, mediaFolder(MediaType.Video))
        assertEquals(Environment.DIRECTORY_MOVIES, mediaFolder(MediaType.Gifv))
        assertEquals(Environment.DIRECTORY_MUSIC, mediaFolder(MediaType.Audio))
        assertEquals(Environment.DIRECTORY_DOWNLOADS, mediaFolder(MediaType.Unknown))
    }

    @Test
    fun `names the MIME type of each type`() {
        assertEquals("image/*", mediaMimeType(MediaType.Image))
        assertEquals("video/*", mediaMimeType(MediaType.Video))
        assertEquals("video/*", mediaMimeType(MediaType.Gifv))
        assertEquals("audio/*", mediaMimeType(MediaType.Audio))
        assertEquals("*/*", mediaMimeType(MediaType.Unknown))
    }
}
