package zone.thewired.droid.feature.compose

import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

/** Which languages the picker offers, and what it calls them. */
class LanguageChoicesTest {
    private val iso = Locale.getISOLanguages().sorted()

    @Test
    fun `offers the default, then the device's languages, then every other, each once`() {
        val choices = languageChoices("de", listOf("en", "DE"))
        assertEquals(listOf("de", "en") + iso.filterNot { it == "de" || it == "en" }, choices)
    }

    @Test
    fun `without a default or device languages offers the ISO list`() {
        assertEquals(iso, languageChoices(null, emptyList()))
    }

    @Test
    fun `leaves blank codes out`() {
        assertEquals(iso, languageChoices("", listOf(" ")))
    }

    @Test
    fun `names a language in that language`() {
        assertEquals("Deutsch", languageName("de"))
        assertEquals("English", languageName("en"))
    }

    @Test
    fun `calls a code without a name by the code`() {
        assertEquals("1", languageName("1"))
    }
}
