package zone.thewired.droid.core.testing

import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigKind
import zone.thewired.droid.core.protocol.admin.ConfigValue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ConfigSamplesTest {
    /** Fields for the snapshot under test. */
    private enum class SampleField(
        override val kind: ConfigKind,
    ) : ConfigField {
        /** A text field. */
        Name(ConfigKind.Text),

        /** A choice field. */
        Mode(ConfigKind.Choice),
    }

    @Test
    fun `every kind has a sample value`() {
        val samples = ConfigKind.entries.map { ConfigSamples.value(it) }

        assertEquals(ConfigKind.entries.size, samples.size)
        assertEquals(ConfigValue.Decimal(0.1), ConfigSamples.value(ConfigKind.Decimal))
    }

    @Test
    fun `a snapshot holds every field with options for choices`() {
        val snapshot = ConfigSamples.snapshot(SampleField.entries, needsReboot = true)

        assertEquals(setOf<ConfigField>(SampleField.Name, SampleField.Mode), snapshot.settings.keys)
        assertEquals(ConfigSamples.OPTIONS, snapshot.settings.getValue(SampleField.Mode).options)
        assertTrue(
            snapshot.settings
                .getValue(SampleField.Name)
                .options
                .isEmpty(),
        )
        assertTrue(snapshot.isRebootNeeded)
    }
}
