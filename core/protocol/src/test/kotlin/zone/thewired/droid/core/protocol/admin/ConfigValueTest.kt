package zone.thewired.droid.core.protocol.admin

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ConfigValueTest {
    /** A field for the settings under test. */
    private enum class SampleField(
        override val kind: ConfigKind,
    ) : ConfigField {
        /** A map field. */
        Verify(ConfigKind.TextMap),
    }

    @Test
    fun `a dictionary is not a keyword list with the same entries`() {
        val entries = mapOf("verify" to ConfigValue.Text("verify_peer"))
        val dictionary = ConfigValue.Dictionary(entries)

        assertEquals(entries, dictionary.entries)
        assertNotEquals<ConfigValue>(ConfigValue.Keyword(entries), dictionary)
    }

    @Test
    fun `a setting has no options and is not stored unless said`() {
        val setting = ConfigSetting(SampleField.Verify, ConfigValue.Empty)

        assertTrue(setting.options.isEmpty())
        assertFalse(setting.isStored)
    }
}
