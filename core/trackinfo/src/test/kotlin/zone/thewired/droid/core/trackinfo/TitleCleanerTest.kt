package zone.thewired.droid.core.trackinfo

import kotlin.test.Test
import kotlin.test.assertEquals

/** Each function of [TitleCleaner] against a table of real-looking names. */
class TitleCleanerTest {
    @Test
    fun `cleans titles`() {
        listOf(
            "Duvet (Official Video)" to "Duvet",
            "Duvet [Official Music Video]" to "Duvet",
            "Duvet (Lyrics)" to "Duvet",
            "Duvet (Official Audio) [HD]" to "Duvet",
            "Duvet | Official Video" to "Duvet",
            "Here Comes the Sun - Remastered 2009" to "Here Comes the Sun",
            "Song (2011 Remaster)" to "Song",
            "Never Gonna Give You Up (Official Video) (4K Remaster)" to "Never Gonna Give You Up",
            """"Duvet"""" to "Duvet",
            "  Duvet   live  " to "Duvet live",
            "Video Killed the Radio Star" to "Video Killed the Radio Star",
        ).forEach { (raw, expected) ->
            assertEquals(expected, TitleCleaner.cleanTitle(raw), "cleanTitle of <$raw>")
        }
    }

    @Test
    fun `splits an artist from a title`() {
        listOf(
            "bôa - Duvet (Official Video)" to ("bôa" to "Duvet"),
            "bôa – Duvet" to ("bôa" to "Duvet"),
            "Artist - Song - Live" to ("Artist" to "Song - Live"),
            "Duvet" to null,
            " - Duvet" to null,
            "bôa - (Official Video)" to null,
        ).forEach { (raw, expected) ->
            assertEquals(expected, TitleCleaner.splitArtist(raw), "splitArtist of <$raw>")
        }
    }

    @Test
    fun `cleans channel names`() {
        listOf(
            "bôa - Topic" to "bôa",
            "TaylorSwiftVEVO" to "TaylorSwift",
            "Daft Punk Official" to "Daft Punk",
            "Erin" to "Erin",
        ).forEach { (raw, expected) ->
            assertEquals(expected, TitleCleaner.cleanChannel(raw), "cleanChannel of <$raw>")
        }
    }
}
