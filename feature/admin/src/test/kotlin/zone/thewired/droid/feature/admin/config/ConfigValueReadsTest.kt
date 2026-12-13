package zone.thewired.droid.feature.admin.config

import zone.thewired.droid.core.protocol.admin.ConfigValue
import kotlin.test.Test
import kotlin.test.assertEquals

/** Tests what each reader takes from each shape of value. */
class ConfigValueReadsTest {
    /** One value of every shape. */
    private val shapes: List<ConfigValue> =
        listOf(
            ConfigValue.Text("a"),
            ConfigValue.Whole(2),
            ConfigValue.Decimal(0.5),
            ConfigValue.Flag(true),
            ConfigValue.Items(listOf(ConfigValue.Text("b"))),
            ConfigValue.Tuple(emptyList()),
            ConfigValue.Keyword(emptyMap()),
            ConfigValue.Dictionary(emptyMap()),
            ConfigValue.Empty,
        )

    /** Checks that [read] answers [expected] for the shapes it names and null for every other one. */
    private fun <T> assertReads(
        expected: Map<ConfigValue, T>,
        read: (ConfigValue) -> T?,
    ) {
        shapes.forEach { assertEquals(expected[it], read(it), "reading $it") }
    }

    @Test
    fun `readers answer their own shape and null for others`() {
        assertReads(mapOf(shapes[3] to true, ConfigValue.Empty to false)) { it.flagOrNull() }
        assertReads(mapOf(shapes[1] to 2L)) { it.wholeOrNull() }
        assertReads(mapOf(shapes[1] to 2.0, shapes[2] to 0.5)) { it.decimalOrNull() }
        assertReads(mapOf(shapes[0] to "a", ConfigValue.Empty to "")) { it.textOrNull() }
        assertReads(mapOf(shapes[4] to listOf("b"), ConfigValue.Empty to emptyList())) { it.textsOrNull() }
    }

    @Test
    fun `items holding something else than text are no list of texts`() {
        val mixed = ConfigValue.Items(listOf(ConfigValue.Text("a"), ConfigValue.Whole(1)))
        assertEquals(null, mixed.textsOrNull())
    }
}
