package zone.thewired.droid.core.testing

import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class MockHttpTest {
    private val client = mockHttpClient(mapOf("https://a.test/x" to "{}"))

    @Test
    fun `serves a known url as json`() =
        runTest {
            val response = client.get("https://a.test/x")
            assertEquals(HttpStatusCode.OK, response.status)
            assertEquals(ContentType.Application.Json.toString(), response.headers[HttpHeaders.ContentType])
            assertEquals("{}", response.bodyAsText())
        }

    @Test
    fun `answers 404 for anything else`() =
        runTest {
            assertEquals(HttpStatusCode.NotFound, client.get("https://a.test/y").status)
        }
}
