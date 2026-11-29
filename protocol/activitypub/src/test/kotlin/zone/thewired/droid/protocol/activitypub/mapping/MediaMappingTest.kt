package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.model.MediaType
import zone.thewired.droid.protocol.activitypub.api.entity.MediaEntity
import zone.thewired.droid.protocol.activitypub.api.entity.MediaMetaEntity
import zone.thewired.droid.protocol.activitypub.api.entity.MediaSizeEntity
import kotlin.test.Test
import kotlin.test.assertEquals

class MediaMappingTest {
    @Test
    fun `maps every known type ignoring case and an unknown one to Unknown`() {
        val expected =
            mapOf(
                "image" to MediaType.Image,
                "video" to MediaType.Video,
                "gifv" to MediaType.Gifv,
                "audio" to MediaType.Audio,
                "IMAGE" to MediaType.Image,
                "GifV" to MediaType.Gifv,
                "unknown" to MediaType.Unknown,
                "document" to MediaType.Unknown,
                "" to MediaType.Unknown,
            )
        for ((text, type) in expected) {
            assertEquals(type, MediaEntity(id = "1", type = text).toMedia().type, text)
        }
    }

    @Test
    fun `maps a full attachment with its original size`() {
        val entity =
            MediaEntity(
                id = "9",
                type = "video",
                url = "https://m.example/v.mp4",
                previewUrl = "https://m.example/v.png",
                remoteUrl = "https://far.example/v.mp4",
                description = "A clip",
                blurhash = "LEHV6n",
                meta = MediaMetaEntity(original = MediaSizeEntity(width = 640, height = 480)),
            )
        val expected =
            MediaAttachment(
                id = "9",
                type = MediaType.Video,
                url = "https://m.example/v.mp4",
                previewUrl = "https://m.example/v.png",
                description = "A clip",
                blurhash = "LEHV6n",
                width = 640,
                height = 480,
            )
        assertEquals(expected, entity.toMedia())
    }

    @Test
    fun `falls back from url to remote url to empty`() {
        val remote = MediaEntity(id = "1", type = "image", url = "", remoteUrl = "https://far.example/a.png")
        assertEquals("https://far.example/a.png", remote.toMedia().url)
        assertEquals("", MediaEntity(id = "1", type = "image").toMedia().url)
        assertEquals("", MediaEntity(id = "1", type = "image", remoteUrl = " ").toMedia().url)
        val direct = MediaEntity(id = "1", type = "image", url = "https://m.example/a.png")
        assertEquals("https://m.example/a.png", direct.toMedia().url)
    }

    @Test
    fun `maps a blank preview url to null`() {
        assertEquals(null, MediaEntity(id = "1", type = "image", previewUrl = "").toMedia().previewUrl)
        assertEquals(null, MediaEntity(id = "1", type = "image", previewUrl = null).toMedia().previewUrl)
    }

    @Test
    fun `leaves the size null without meta or original`() {
        val withoutMeta = MediaEntity(id = "1", type = "image").toMedia()
        assertEquals(null, withoutMeta.width)
        assertEquals(null, withoutMeta.height)
        val withoutOriginal = MediaEntity(id = "1", type = "image", meta = MediaMetaEntity()).toMedia()
        assertEquals(null, withoutOriginal.width)
        assertEquals(null, withoutOriginal.height)
    }
}
