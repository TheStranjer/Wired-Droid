package zone.thewired.droid.core.trackinfo

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import org.junit.Rule
import zone.thewired.droid.core.testing.FailureDiagnostics
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * [HttpTrackLookup] against a mock engine. The requests run in `runBlocking`: the engine answers on its own
 * thread, and virtual time would skip past the request timeout while it does.
 */
class HttpTrackLookupTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    @Test
    fun `gives the body of a good answer and says who is asking`() =
        runBlocking {
            val requests = mutableListOf<HttpRequestData>()
            val http =
                HttpClient(
                    MockEngine { request ->
                        requests += request
                        respond("hello")
                    },
                )

            val body = lookup(http).text(ADDRESS, mapOf("X-Extra" to "yes"))

            assertEquals("hello", body)
            val sent = requests.single()
            assertEquals(TRACK_LOOKUP_USER_AGENT, sent.headers[HttpHeaders.UserAgent])
            assertEquals("yes", sent.headers["X-Extra"])
        }

    @Test
    fun `gives null for an answer that is not a success`() =
        runBlocking {
            val http = HttpClient(MockEngine { respond("", HttpStatusCode.NotFound) })

            assertNull(lookup(http).text(ADDRESS))
        }

    @Test
    fun `gives null when the connection fails`() =
        runBlocking {
            val http = HttpClient(MockEngine { throw IOException("down") })

            assertNull(lookup(http).text(ADDRESS))
        }

    @Test
    fun `decodes only the expected shape`() {
        val probe = lookup(answering("unused"))

        assertEquals("hi", probe.read(String.serializer(), """"hi""""))
        assertNull(probe.read(String.serializer(), """{"a":"b"}"""))
        assertNull(probe.read(RejectingStrategy, """"hi""""))
    }

    @Test
    fun `lookup returns what resolve returns`() =
        runBlocking {
            val result = lookup(answering(""""Duvet"""")).lookup(Url(ADDRESS))

            val guess = TrackGuess(title = "Duvet", externalLink = ADDRESS, source = "probe")
            assertEquals<LookupResult>(LookupResult.Found(guess), result)
        }

    /** A client that answers every request with [body]. */
    private fun answering(body: String): HttpClient = HttpClient(MockEngine { respond(body) })

    /** A lookup over [http] that writes to the test's trace. */
    private fun lookup(http: HttpClient): ProbeLookup = ProbeLookup(http, diagnostics)

    /** A lookup that reads a JSON string as the title, and opens up the base class's helpers. */
    private class ProbeLookup(
        http: HttpClient,
        diagnostics: FailureDiagnostics,
    ) : HttpTrackLookup(http, diagnostics.log) {
        override val name: String = "probe"
        override val priority: Int = 1

        override fun handles(url: Url): Boolean = true

        override suspend fun resolve(url: Url): LookupResult {
            val title = fetchText(url.toString())?.let { decodeJson(String.serializer(), it) }
            return if (title == null) {
                LookupResult.Failed("no title")
            } else {
                LookupResult.Found(TrackGuess(title = title, externalLink = url.toString(), source = name))
            }
        }

        /** [fetchText], for the tests. */
        suspend fun text(
            address: String,
            headers: Map<String, String> = emptyMap(),
        ): String? = fetchText(address, headers)

        /** [decodeJson], for the tests. */
        fun <T> read(
            strategy: DeserializationStrategy<T>,
            text: String,
        ): T? = decodeJson(strategy, text)
    }

    /** A strategy that refuses every value the way a model's own checks do. */
    private object RejectingStrategy : DeserializationStrategy<String> {
        override val descriptor: SerialDescriptor = String.serializer().descriptor

        override fun deserialize(decoder: Decoder): String = throw IllegalArgumentException("rejected")
    }

    private companion object {
        const val ADDRESS = "https://music.example/track"
    }
}
