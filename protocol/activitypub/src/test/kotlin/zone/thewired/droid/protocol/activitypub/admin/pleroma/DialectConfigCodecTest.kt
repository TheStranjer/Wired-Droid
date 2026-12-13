package zone.thewired.droid.protocol.activitypub.admin.pleroma

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.JsonUnquotedLiteral
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** A keyword list of two settings. */
private const val KEYWORDS = """[{"tuple":[":name","Hyperborea"]},{"tuple":[":limit",5000]}]"""

/** A list holding a domain and its reason. */
private const val DOMAIN_PAIRS = """[{"tuple":["spam.example","spam"]}]"""

/** The two rate limits of signed out and signed in. */
private const val RATE_PAIRS = """[{"tuple":[1000,10]},{"tuple":[1000,30]}]"""

/** A map the server keeps as a map. */
private const val MAP = """{":verify":"verify_peer","depth":2}"""

/** A JSON string. */
private const val QUOTED_WORD = """"Wired""""

/** A JSON string that holds a number. */
private const val QUOTED_NUMBER = """"5""""

class DialectConfigCodecTest {
    /** The codec under test. */
    private val codec = DialectConfigCodec.PLEROMA

    /** The neutral value of the JSON [text]. */
    private fun decoded(text: String): ConfigValue = codec.decode(ApiJson.parseToJsonElement(text))

    /** The text value [text]. */
    private fun text(text: String): ConfigValue = ConfigValue.Text(text)

    /** The tuple of the whole numbers [first] and [second]. */
    private fun rate(
        first: Long,
        second: Long,
    ): ConfigValue = ConfigValue.Tuple(listOf(ConfigValue.Whole(first), ConfigValue.Whole(second)))

    @Test
    fun `a keyword list decodes to named settings without colons`() {
        assertEquals(
            ConfigValue.Keyword(mapOf("name" to text("Hyperborea"), "limit" to ConfigValue.Whole(5000))),
            decoded(KEYWORDS),
        )
    }

    @Test
    fun `a list of non-keyword tuples decodes to items of tuples`() {
        assertEquals(
            ConfigValue.Items(listOf(ConfigValue.Tuple(listOf(text("spam.example"), text("spam"))))),
            decoded(DOMAIN_PAIRS),
        )
        assertEquals(ConfigValue.Items(listOf(rate(1000, 10), rate(1000, 30))), decoded(RATE_PAIRS))
    }

    @Test
    fun `a list that only partly looks like keywords stays items`() {
        val json = """[{"tuple":[":a",1]},{"tuple":[":b",1,2]},{"tuple":["c",1]},"d"]"""

        val value = assertIs<ConfigValue.Items>(decoded(json))

        assertEquals(4, value.items.size)
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Test
    fun `an unquoted word that is no other scalar stays text`() {
        assertEquals(text("word"), codec.decode(JsonUnquotedLiteral("word")))
    }

    @Test
    fun `scalars decode by their JSON type`() {
        assertEquals(text("Wired"), decoded(QUOTED_WORD))
        assertEquals(text("5"), decoded(QUOTED_NUMBER))
        assertEquals(ConfigValue.Flag(true), decoded("true"))
        assertEquals(ConfigValue.Whole(5000), decoded("5000"))
        assertEquals(ConfigValue.Decimal(0.1), decoded("0.1"))
        assertEquals(ConfigValue.Empty, decoded("null"))
    }

    @Test
    fun `an object without tuple decodes to a dictionary`() {
        assertEquals(
            ConfigValue.Dictionary(mapOf(":verify" to text("verify_peer"), "depth" to ConfigValue.Whole(2))),
            decoded(MAP),
        )
    }

    @Test
    fun `an empty array is empty items`() {
        assertEquals(ConfigValue.Items(emptyList()), decoded("[]"))
    }

    @Test
    fun `encoding round-trips every shape`() {
        val samples =
            listOf(
                KEYWORDS,
                DOMAIN_PAIRS,
                RATE_PAIRS,
                MAP,
                QUOTED_WORD,
                QUOTED_NUMBER,
                "true",
                "5000",
                "0.1",
                "null",
                "[]",
            )

        samples.forEach { sample ->
            val json = ApiJson.parseToJsonElement(sample)
            assertEquals(json, codec.encode(codec.decode(json)))
        }
    }

    @Test
    fun `the dialect wraps tuples`() {
        val pair = ConfigValue.Tuple(listOf(text("a"), text("b")))
        val plain = DialectConfigCodec(isTupleWrapped = false)

        assertEquals(ApiJson.parseToJsonElement("""{"tuple":["a","b"]}"""), codec.encode(pair))
        assertEquals(ApiJson.parseToJsonElement("""["a","b"]"""), plain.encode(pair))
        assertEquals(
            ApiJson.parseToJsonElement("""[{"tuple":[":name","a"]}]"""),
            plain.encode(ConfigValue.Keyword(mapOf("name" to text("a")))),
        )
    }
}
