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

    /** A text value of [text]. */
    private fun text(text: String): ConfigValue = ConfigValue.Text(text)

    /** A tuple of [items]. */
    private fun tuple(vararg items: ConfigValue): ConfigValue = ConfigValue.Tuple(items.toList())

    /** A list of [items]. */
    private fun items(vararg items: ConfigValue): ConfigValue = ConfigValue.Items(items.toList())

    /** A rate limit of [requests] every [window] milliseconds, as a tuple. */
    private fun limit(
        window: Long,
        requests: Long,
    ): ConfigValue = tuple(ConfigValue.Whole(window), ConfigValue.Whole(requests))

    @Test
    fun `a pair reads from a tuple two items or one text`() {
        assertEquals("a" to "b", tuple(text("a"), text("b")).pairOrNull())
        assertEquals("a" to "b", items(text("a"), text("b")).pairOrNull())
        assertEquals("a" to "", text("a").pairOrNull())
        assertEquals("" to "", ConfigValue.Empty.pairOrNull())
        val others =
            listOf(
                tuple(text("a")),
                items(text("a"), ConfigValue.Whole(1)),
                ConfigValue.Whole(1),
                ConfigValue.Decimal(0.5),
                ConfigValue.Flag(true),
                ConfigValue.Keyword(emptyMap()),
                ConfigValue.Dictionary(emptyMap()),
            )
        others.forEach { assertEquals(null, it.pairOrNull(), "reading $it") }
    }

    @Test
    fun `a pair list reads mixed entries`() {
        val mixed = items(text("a"), tuple(text("b"), text("why")), items(text("c"), text("because")))
        assertEquals(listOf("a" to "", "b" to "why", "c" to "because"), mixed.pairsOrNull())
        assertEquals(emptyList(), ConfigValue.Empty.pairsOrNull())
        assertEquals(null, items(tuple(text("a"), text("b"), text("c"))).pairsOrNull())
        assertEquals(null, items(text("a"), ConfigValue.Empty).pairsOrNull())
        shapes
            .filterNot { it is ConfigValue.Items || it == ConfigValue.Empty }
            .forEach { assertEquals(null, it.pairsOrNull(), "reading $it") }
    }

    @Test
    fun `a rate reads empty one tuple or two`() {
        val signedOut = RateLimit(windowMillis = 1_000, requests = 10)
        val signedIn = RateLimit(windowMillis = 1_000, requests = 30)
        assertEquals(ConfigRate(everyone = null), ConfigValue.Empty.rateOrNull())
        assertEquals(ConfigRate(everyone = signedOut), limit(1_000, 10).rateOrNull())
        assertEquals(
            ConfigRate(everyone = signedOut, signedIn = signedIn),
            items(limit(1_000, 10), limit(1_000, 30)).rateOrNull(),
        )
    }

    @Test
    fun `a rate spelled as plain lists reads too`() {
        val one = items(ConfigValue.Whole(1_000), ConfigValue.Whole(10))
        val other = items(ConfigValue.Whole(1_000), ConfigValue.Whole(30))
        val signedOut = RateLimit(windowMillis = 1_000, requests = 10)
        val signedIn = RateLimit(windowMillis = 1_000, requests = 30)
        assertEquals(ConfigRate(everyone = signedOut), one.rateOrNull())
        assertEquals(ConfigRate(everyone = signedOut, signedIn = signedIn), items(one, other).rateOrNull())
    }

    @Test
    fun `other shapes are no rate`() {
        val good = limit(1_000, 10)
        val others =
            listOf(
                tuple(ConfigValue.Whole(1)),
                tuple(text("a"), ConfigValue.Whole(1)),
                tuple(ConfigValue.Whole(1), text("a")),
                items(good),
                items(good, text("a")),
                items(text("a"), good),
                text("a"),
                ConfigValue.Whole(1),
                ConfigValue.Decimal(0.5),
                ConfigValue.Flag(true),
                ConfigValue.Keyword(emptyMap()),
                ConfigValue.Dictionary(emptyMap()),
            )
        others.forEach { assertEquals(null, it.rateOrNull(), "reading $it") }
    }

    @Test
    fun `a rate writes back what it read`() {
        val forms = listOf(ConfigValue.Empty, limit(1_000, 10), items(limit(1_000, 10), limit(500, 30)))
        forms.forEach { assertEquals(it, it.rateOrNull()?.toValue()) }
    }

    @Test
    fun `map entries read from keyword and dictionary`() {
        val entries = mapOf("a" to text("1"), "b" to text("2"))
        val read = listOf("a" to "1", "b" to "2")
        assertEquals(read, ConfigValue.Keyword(entries).entriesOrNull())
        assertEquals(read, ConfigValue.Dictionary(entries).entriesOrNull())
        val mixed = mapOf("a" to text("1"), "b" to ConfigValue.Whole(2))
        assertEquals(null, ConfigValue.Keyword(mixed).entriesOrNull())
        assertEquals(null, ConfigValue.Dictionary(mixed).entriesOrNull())
        listOf(shapes[0], shapes[1], shapes[2], shapes[3], shapes[5])
            .forEach { assertEquals(null, it.entriesOrNull(), "reading $it") }
    }

    @Test
    fun `an empty list reads as an empty map`() {
        assertEquals(emptyList(), ConfigValue.Items(emptyList()).entriesOrNull())
        assertEquals(emptyList(), ConfigValue.Empty.entriesOrNull())
        assertEquals(null, items(text("a")).entriesOrNull())
    }
}
