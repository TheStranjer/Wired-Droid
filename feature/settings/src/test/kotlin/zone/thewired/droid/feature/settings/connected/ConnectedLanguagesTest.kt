package zone.thewired.droid.feature.settings.connected

import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

/** Which languages the picker offers, and what it calls them. */
class ConnectedLanguagesTest {
    @Test
    fun `kept languages come first, then the device's, then every other`() {
        val choices = connectedLanguageChoices(listOf("ja", "ast"), listOf("fr"))
        assertEquals(listOf("ja", "ast", "fr"), choices.take(3))
        assertEquals(Locale.getISOLanguages().toSet() + "ast", choices.toSet())
        assertEquals(choices.drop(3).sorted(), choices.drop(3))
    }

    @Test
    fun `codes are lowercased and repeats dropped`() {
        val choices = connectedLanguageChoices(listOf("EN", " "), listOf("en", "De"))
        assertEquals(listOf("en", "de"), choices.take(2))
        assertEquals(choices.distinct(), choices)
    }

    @Test
    fun `a language is named in itself`() {
        assertEquals("Deutsch", languageName("de"))
    }

    @Test
    fun `a code with no name stays a code`() {
        assertEquals("zz", languageName("zz"))
    }
}
