package zone.thewired.droid.core.testing.session

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigKind
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.ConfigSamples
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.testing.session.FakeDefaults.UNSUPPORTED
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeAdminConfigApiTest {
    /** A field for the config calls. */
    private enum class SampleField(
        override val kind: ConfigKind,
    ) : ConfigField {
        /** A text field. */
        Name(ConfigKind.Text),

        /** A switch. */
        Open(ConfigKind.Flag),
    }

    @Test
    fun `the fake config api records calls and answers what tests set`() =
        runTest {
            val config = FakeAccountSession(SampleData.accountKey()).admin.config
            val answer = Outcome.Success(ConfigSamples.snapshot(listOf(SampleField.Name)))
            config.save = { answer }

            assertEquals(answer, config.save(mapOf(SampleField.Name to ConfigValue.Text("x"))))
            assertEquals(listOf("save Name"), config.calls)
            assertEquals(UNSUPPORTED, config.restart())
            assertEquals(UNSUPPORTED, config.config())
            assertEquals(UNSUPPORTED, config.descriptions())
            assertEquals(UNSUPPORTED, config.reset(setOf(SampleField.Open, SampleField.Name)))
            assertEquals(UNSUPPORTED, config.needsReboot())
            assertEquals(
                listOf("save Name", "restart", "config", "descriptions", "reset Name,Open", "needsReboot"),
                config.calls,
            )
        }
}
