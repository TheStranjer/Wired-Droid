package zone.thewired.droid.protocol.activitypub.api

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

class ApiClientTest {
    @Serializable
    private data class Item(
        val id: String,
    )

    /** A time source that only moves when a test says so. */
    private class SteppedTimeSource : TimeSource {
        var millis: Long = 0

        override fun markNow(): TimeMark =
            object : TimeMark {
                private val start = millis

                override fun elapsedNow(): Duration = (millis - start).milliseconds
            }
    }

    private val requests = mutableListOf<HttpRequestData>()
    private val lines = mutableListOf<String>()
    private val levels = mutableListOf<LogLevel>()
    private val time = SteppedTimeSource()

    private fun apiClient(
        onUnauthorized: () -> Unit = {},
        handler: MockRequestHandler,
    ): ApiClient {
        val engine =
            MockEngine { request ->
                requests += request
                handler(this, request)
            }
        val sink =
            LogSink { level, tag, message ->
                levels += level
                lines += "$tag: $message"
            }
        return ApiClient(
            http = HttpClient(engine),
            server = ServerAddress("example.social"),
            token = TOKEN,
            log = sink,
            timeSource = time,
            onUnauthorized = onUnauthorized,
        )
    }

    private fun answering(
        status: HttpStatusCode = HttpStatusCode.OK,
        body: String = "",
        headers: Headers = headersOf(),
        onUnauthorized: () -> Unit = {},
    ): ApiClient = apiClient(onUnauthorized) { respond(content = body, status = status, headers = headers) }

    private suspend fun failureOf(
        status: HttpStatusCode,
        body: String = "",
        headers: Headers = headersOf(),
    ): SessionError = assertIs<Outcome.Failure>(answering(status, body, headers).get<Item>(PATH)).error

    @Test
    fun `get decodes the body and sends the token and the accept header`() =
        runTest {
            val outcome =
                answering(body = """[{"id":"1"},{"id":"2","extra":true}]""")
                    .get<List<Item>>(PATH, query = mapOf("limit" to "2"))
            assertEquals(
                Outcome.Success(Response(body = listOf(Item("1"), Item("2")), next = null, previous = null)),
                outcome,
            )
            val request = requests.single()
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("https://example.social$PATH?limit=2", request.url.toString())
            assertEquals("Bearer $TOKEN", request.headers[HttpHeaders.Authorization])
            assertEquals("application/json", request.headers[HttpHeaders.Accept])
        }

    @Test
    fun `get reads both page cursors from the link header`() =
        runTest {
            val link =
                """<https://example.social$PATH?max_id=100>; rel="next", <https://example.social$PATH?min_id=200>; rel="prev""""
            val outcome = answering(body = "[]", headers = headersOf(HttpHeaders.Link, link)).get<List<Item>>(PATH)
            val expected = Response(emptyList<Item>(), next = Cursor("max_id=100"), previous = Cursor("min_id=200"))
            assertEquals(Outcome.Success(expected), outcome)
        }

    @Test
    fun `get appends a cursor to the query`() =
        runTest {
            val query = mapOf("limit" to "20").withCursor(Cursor("max_id=100"))
            assertIs<Outcome<*>>(answering(body = "[]").get<List<Item>>(PATH, query))
            assertEquals("https://example.social$PATH?limit=20&max_id=100", requests.single().url.toString())
        }

    @Test
    fun `post sends the form`() =
        runTest {
            val form = mapOf("status" to listOf("hello"), "media_ids[]" to listOf("1", "2"))
            val outcome = answering(body = """{"id":"9"}""").post<Item>(PATH, form)
            assertEquals(Outcome.Success(Response(Item("9"), null, null)), outcome)
            val request = requests.single()
            assertEquals(HttpMethod.Post, request.method)
            val sent = assertIs<FormDataContent>(request.body).formData
            assertEquals(listOf("hello"), sent.getAll("status"))
            assertEquals(listOf("1", "2"), sent.getAll("media_ids[]"))
        }

    @Test
    fun `post without a form sends an empty one`() =
        runTest {
            assertIs<Outcome<*>>(answering(body = """{"id":"9"}""").post<Item>(PATH))
            assertTrue(assertIs<FormDataContent>(requests.single().body).formData.isEmpty())
        }

    @Test
    fun `postJson sends the json`() =
        runTest {
            val body = buildJsonObject { put("status", "hello") }
            val outcome = answering(body = """{"id":"9"}""").postJson<Item>(PATH, body)
            assertEquals(Outcome.Success(Response(Item("9"), null, null)), outcome)
            val sent = assertIs<TextContent>(requests.single().body)
            assertEquals("""{"status":"hello"}""", sent.text)
            assertEquals(ContentType.Application.Json, sent.contentType.withoutParameters())
            assertEquals(HttpMethod.Post, requests.single().method)
            assertNull(requests.single().headers["Idempotency-Key"])
        }

    @Test
    fun `postJson sends the extra headers`() =
        runTest {
            val headers = mapOf("Idempotency-Key" to "abc", "X-Other" to "1")
            val outcome = answering(body = """{"id":"9"}""").postJson<Item>(PATH, buildJsonObject { }, headers)
            assertIs<Outcome.Success<*>>(outcome)
            assertEquals("abc", requests.single().headers["Idempotency-Key"])
            assertEquals("1", requests.single().headers["X-Other"])
            assertEquals("Bearer $TOKEN", requests.single().headers[HttpHeaders.Authorization])
        }

    @Test
    fun `patchJson sends the json with the patch method`() =
        runTest {
            val body = buildJsonObject { put("theme", "lain") }
            val outcome = answering(body = """{"id":"9"}""").patchJson<Item>(PATH, body)
            assertEquals(Outcome.Success(Response(Item("9"), null, null)), outcome)
            val request = requests.single()
            assertEquals(HttpMethod.Patch, request.method)
            val sent = assertIs<TextContent>(request.body)
            assertEquals("""{"theme":"lain"}""", sent.text)
            assertEquals(ContentType.Application.Json, sent.contentType.withoutParameters())
            assertEquals("Bearer $TOKEN", request.headers[HttpHeaders.Authorization])
        }

    @Test
    fun `deletes with repeated query parameters`() =
        runTest {
            val query = mapOf("ids[]" to listOf("1", "2"))
            val outcome = answering(body = "{}").delete<Unit>(PATH, query)
            assertEquals(Outcome.Success(Response(Unit, null, null)), outcome)
            val request = requests.single()
            assertEquals(HttpMethod.Delete, request.method)
            assertEquals(listOf("1", "2"), request.url.parameters.getAll("ids[]"))
        }

    @Test
    fun `putJson sends the json with the put method`() =
        runTest {
            val body = buildJsonObject { put("description", "a cat") }
            val outcome = answering(body = """{"id":"9"}""").putJson<Item>(PATH, body)
            assertEquals(Outcome.Success(Response(Item("9"), null, null)), outcome)
            val request = requests.single()
            assertEquals(HttpMethod.Put, request.method)
            val sent = assertIs<TextContent>(request.body)
            assertEquals("""{"description":"a cat"}""", sent.text)
            assertEquals(ContentType.Application.Json, sent.contentType.withoutParameters())
            assertEquals("Bearer $TOKEN", request.headers[HttpHeaders.Authorization])
        }

    @Test
    fun `delete maps any body to unit`() =
        runTest {
            val withBody = answering(body = "{}").delete<Unit>(PATH)
            assertEquals(Outcome.Success(Response(Unit, null, null)), withBody)
            val withoutBody = answering(status = HttpStatusCode.NoContent).delete<Unit>(PATH)
            assertEquals(Outcome.Success(Response(Unit, null, null)), withoutBody)
            assertEquals(HttpMethod.Delete, requests.first().method)
        }

    @Test
    fun `put sends an empty put and decodes the answer`() =
        runTest {
            val outcome = answering(body = """{"id":"7"}""").put<Item>(PATH)
            assertEquals(Outcome.Success(Response(Item("7"), null, null)), outcome)
            assertEquals(HttpMethod.Put, requests.single().method)
            assertEquals("Bearer $TOKEN", requests.single().headers[HttpHeaders.Authorization])
        }

    @Test
    fun `postMultipart sends the parts and returns the json`() =
        runTest {
            val parts = formData { append("description", "a cat") }
            val outcome = answering(body = """{"id":"5"}""").postMultipart(PATH, parts)
            val expected: JsonElement = JsonObject(mapOf("id" to JsonPrimitive("5")))
            assertEquals(Outcome.Success(Response(expected, null, null)), outcome)
            assertIs<MultiPartFormDataContent>(requests.single().body)
            assertEquals(HttpMethod.Post, requests.single().method)
        }

    @Test
    fun `patchMultipart sends the parts with patch and returns the json`() =
        runTest {
            val parts = formData { append("note", "hello") }
            val outcome = answering(body = """{"id":"5"}""").patchMultipart(PATH, parts)
            val expected: JsonElement = JsonObject(mapOf("id" to JsonPrimitive("5")))
            assertEquals(Outcome.Success(Response(expected, null, null)), outcome)
            assertIs<MultiPartFormDataContent>(requests.single().body)
            assertEquals(HttpMethod.Patch, requests.single().method)
        }

    @Test
    fun `postMultipart reports an unreadable answer`() =
        runTest {
            val outcome = answering(body = "<html>").postMultipart(PATH, emptyList())
            assertEquals(Outcome.Failure(SessionError.Server(200, "unreadable answer")), outcome)
        }

    @Test
    fun `401 means unauthorized and 403 forbidden`() =
        runTest {
            assertEquals(SessionError.Unauthorized, failureOf(HttpStatusCode.Unauthorized))
            assertEquals(SessionError.Forbidden, failureOf(HttpStatusCode.Forbidden))
        }

    @Test
    fun `a 401 answer is reported once`() =
        runTest {
            var reports = 0
            val client = answering(status = HttpStatusCode.Unauthorized, onUnauthorized = { reports++ })
            assertEquals(Outcome.Failure(SessionError.Unauthorized), client.get<Item>(PATH))
            assertEquals(1, reports)
        }

    @Test
    fun `other failures are not reported`() =
        runTest {
            var reports = 0
            val count: () -> Unit = { reports++ }
            val statuses =
                listOf(HttpStatusCode.Forbidden, HttpStatusCode.NotFound, HttpStatusCode.InternalServerError)
            for (status in statuses) {
                assertIs<Outcome.Failure>(answering(status = status, onUnauthorized = count).get<Item>(PATH))
            }
            val unreachable = apiClient(onUnauthorized = count) { throw IOException("connection refused") }
            assertIs<Outcome.Failure>(unreachable.get<Item>(PATH))
            assertEquals(0, reports)
        }

    @Test
    fun `404 means not found`() =
        runTest {
            assertEquals(SessionError.NotFound, failureOf(HttpStatusCode.NotFound))
        }

    @Test
    fun `429 carries the retry-after seconds when they are a number`() =
        runTest {
            val seconds = headersOf(HttpHeaders.RetryAfter, "30")
            assertEquals(SessionError.RateLimited(30), failureOf(HttpStatusCode.TooManyRequests, headers = seconds))
            assertEquals(SessionError.RateLimited(null), failureOf(HttpStatusCode.TooManyRequests))
            val date = headersOf(HttpHeaders.RetryAfter, "Wed, 21 Oct 2026 07:28:00 GMT")
            assertEquals(SessionError.RateLimited(null), failureOf(HttpStatusCode.TooManyRequests, headers = date))
        }

    @Test
    fun `500 carries the error of a json body`() =
        runTest {
            val error = failureOf(HttpStatusCode.InternalServerError, body = """{"error":"Database is down"}""")
            assertEquals(SessionError.Server(500, "Database is down"), error)
        }

    @Test
    fun `500 without a usable error carries the status description`() =
        runTest {
            val description = "Internal Server Error"
            val bodies = listOf("", "<html>oops</html>", "[]", """{"error":null}""", """{"error":""}""", """{"a":1}""")
            for (body in bodies) {
                assertEquals(
                    SessionError.Server(500, description),
                    failureOf(HttpStatusCode.InternalServerError, body = body),
                )
            }
        }

    @Test
    fun `a long error message is cut`() =
        runTest {
            val error = failureOf(HttpStatusCode.BadRequest, body = """{"error":"${"x".repeat(500)}"}""")
            assertEquals(200, assertIs<SessionError.Server>(error).message.length)
        }

    @Test
    fun `a network failure carries its message`() =
        runTest {
            val client = apiClient { throw IOException("connection refused") }
            assertEquals(
                Outcome.Failure(SessionError.Network("connection refused")),
                client.get<Item>(PATH),
            )
            val silent = apiClient { throw IOException() }
            assertEquals(Outcome.Failure(SessionError.Network("")), silent.get<Item>(PATH))
        }

    @Test
    fun `an unreadable body is a server failure with the status`() =
        runTest {
            val outcome = answering(status = HttpStatusCode.Created, body = "<html>").get<Item>(PATH)
            assertEquals(Outcome.Failure(SessionError.Server(201, "unreadable answer")), outcome)
        }

    @Test
    fun `a request is logged with its method, path, status and duration only`() =
        runTest {
            val client =
                apiClient {
                    time.millis += 42
                    respond(content = """{"id":"1"}""", status = HttpStatusCode.OK)
                }
            assertIs<Outcome<*>>(client.get<Item>(PATH, query = mapOf("q" to "private-search")))
            assertEquals(listOf("api: GET $PATH -> 200 in 42ms"), lines)
            assertEquals(listOf(LogLevel.Info), levels)
        }

    @Test
    fun `a failure is logged as a warning with its kind but without the token or the query`() =
        runTest {
            val client = answering(status = HttpStatusCode.NotFound, body = """{"error":"secret detail"}""")
            assertIs<Outcome<*>>(client.get<Item>(PATH, query = mapOf("q" to "private-search")))
            assertEquals(listOf("api: GET $PATH -> 404 in 0ms", "api: GET $PATH failed: NotFound"), lines)
            assertEquals(listOf(LogLevel.Info, LogLevel.Warn), levels)
            val everything = lines.joinToString("\n")
            assertFalse(everything.contains(TOKEN))
            assertFalse(everything.contains("private-search"))
            assertFalse(everything.contains("secret detail"))
        }

    @Test
    fun `a request without an answer is logged as such`() =
        runTest {
            val client = apiClient { throw IOException("boom") }
            assertIs<Outcome<*>>(client.delete<Unit>(PATH))
            assertEquals(listOf("api: DELETE $PATH -> no answer in 0ms", "api: DELETE $PATH failed: Network"), lines)
        }

    private companion object {
        const val PATH = "/api/v1/timelines/home"
        const val TOKEN = "tok-9f8e7d6c"
    }
}
