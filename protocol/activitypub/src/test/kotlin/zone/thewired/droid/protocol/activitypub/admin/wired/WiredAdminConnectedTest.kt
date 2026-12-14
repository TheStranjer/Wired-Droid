package zone.thewired.droid.protocol.activitypub.admin.wired

import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.admin.ConnectedStatus
import zone.thewired.droid.core.protocol.admin.EmbeddingRun
import zone.thewired.droid.core.protocol.admin.EmbeddingStatus
import zone.thewired.droid.core.protocol.admin.LearningStatus
import zone.thewired.droid.core.protocol.admin.TrainedModel
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Instant

/** The path of the Connected report on the server. */
private const val CONNECTED = "/api/v1/wired/admin/connected"

class WiredAdminConnectedTest {
    /** A server that answers the report with [answer]. */
    private fun server(answer: MockAnswer) = MockApi(mapOf(CONNECTED to answer))

    /** A server that answers the report with the fixture [name]. */
    private fun fixtureServer(name: String) = server(MockAnswer(Fixtures.read("api/admin/$name.json")))

    /** The report read from the server [mock]. */
    private suspend fun statusOf(mock: MockApi): ConnectedStatus =
        assertIs<Outcome.Success<ConnectedStatus>>(WiredAdminConnected(mock.client).status()).value

    /** The text model of the full report. */
    private fun fullText() =
        EmbeddingStatus(
            isConfigured = true,
            isEnabled = true,
            model = "3f2a9c",
            embedded = 1234,
            lastRun =
                EmbeddingRun(
                    ranAt = Instant.parse("2026-12-13T10:00:00Z"),
                    embedded = 256,
                    millis = 8123,
                    peakMemoryKb = 612_000,
                    error = null,
                ),
        )

    /** The image model of the full report, whose run failed. */
    private fun fullImage() =
        EmbeddingStatus(
            isConfigured = true,
            isEnabled = false,
            model = null,
            embedded = 0,
            lastRun =
                EmbeddingRun(
                    ranAt = Instant.parse("2026-12-13T09:00:00Z"),
                    embedded = 0,
                    millis = 41,
                    peakMemoryKb = null,
                    error = "out of memory",
                ),
        )

    /** The learned ranking of the full report: an active model and a later training that was not activated. */
    private fun fullLearning() =
        LearningStatus(
            isEnabled = true,
            activeModel =
                TrainedModel(
                    trainedAt = Instant.parse("2026-12-12T03:00:00Z"),
                    rows = 4821,
                    aucModel = 0.71,
                    aucBaseline = 0.66,
                    isActivated = null,
                ),
            lastTraining =
                TrainedModel(
                    trainedAt = Instant.parse("2026-12-13T03:00:00Z"),
                    rows = 4990,
                    aucModel = 0.64,
                    aucBaseline = 0.67,
                    isActivated = false,
                ),
        )

    @Test
    fun `reads every block of the report`() =
        runTest {
            val expected =
                ConnectedStatus(
                    mode = "passive",
                    text = fullText(),
                    image = fullImage(),
                    learning = fullLearning(),
                    followsFromConnected = 12,
                )

            assertEquals(expected, statusOf(fixtureServer("connected-status-wired")))
        }

    @Test
    fun `a report from before learning has no learning and no follows`() =
        runTest {
            val status = statusOf(fixtureServer("connected-status-wired-early"))

            assertNull(status.learning)
            assertNull(status.followsFromConnected)
            val unset =
                EmbeddingStatus(isConfigured = false, isEnabled = false, model = null, embedded = 0, lastRun = null)
            assertEquals(unset, status.text)
        }

    @Test
    fun `asks the admin connected path`() =
        runTest {
            val mock = fixtureServer("connected-status-wired")

            assertEquals("passive", statusOf(mock).mode)
            assertEquals(CONNECTED, mock.path())
        }

    @Test
    fun `a refused report is a failure`() =
        runTest {
            val mock = server(MockAnswer(body = """{"error":"Forbidden"}""", status = HttpStatusCode.Forbidden))

            assertIs<Outcome.Failure>(WiredAdminConnected(mock.client).status())
        }

    @Test
    fun `a run with an unreadable time is dropped`() =
        runTest {
            val body = """{"text":{"last_run":{"ran_at":"soon"}}}"""

            assertNull(statusOf(server(MockAnswer(body))).text.lastRun)
        }

    @Test
    fun `a model with an unreadable time is dropped`() =
        runTest {
            val body = """{"learning":{"active_model":{"trained_at":"soon"}}}"""

            assertNull(statusOf(server(MockAnswer(body))).learning?.activeModel)
        }
}
