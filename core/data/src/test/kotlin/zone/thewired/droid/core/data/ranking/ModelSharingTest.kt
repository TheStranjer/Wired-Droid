package zone.thewired.droid.core.data.ranking

import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.ranking.RankingDoubles.MemoryModels
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.ranking.PersonalModel
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The call that publishes [ModelSharingTest]'s model of 4821 impressions. */
private const val PUBLISHED =
    """write wired-droid-ranking {"device_model":{"schema":1,""" +
        """"weights":[0.5,0.5,0.5,0.5,0.5,0.5,0.5,0.5,0.5,0.5,0.5],""" +
        """"bias":0.1,"trained_at":1765620000000,"rows":4821}}"""

/** The call that removes the server's copy. */
private const val DELETED = """write wired-droid-ranking {"device_model":null}"""

/** Tests what [ModelSharing] sends to the server and takes from it. */
class ModelSharingTest {
    /** Prints the breadcrumbs of a failed test. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** The account whose model travels. */
    private val key = SampleData.accountKey()

    /** The session of the account, on a server with a settings store. */
    private val session = FakeAccountSession(key, Capabilities(setOf(Capability.SettingsStore)))

    /** The models on the phone. */
    private val models = MemoryModels()

    /** Makes the server accept every write and hold nothing. */
    @BeforeTest
    fun setUp() {
        session.settingsStore.read = { Outcome.Success(null) }
        session.settingsStore.write = { _, _ -> Outcome.Success(Unit) }
    }

    /** The sharing under test, over [current]. */
    private fun sharing(current: FakeAccountSession? = session): ModelSharing =
        ModelSharing(SessionProvider { current }, models, diagnostics.log)

    /** A model trained at [trainedAtMillis] on [rows] impressions. */
    private fun model(
        rows: Int = 4821,
        trainedAtMillis: Long = 1_765_620_000_000,
    ): PersonalModel =
        PersonalModel(
            schema = 1,
            weights = List(11) { 0.5 },
            bias = 0.1,
            trainedAtMillis = trainedAtMillis,
            rows = rows,
        )

    /** Makes the server hold [remote]. */
    private fun serve(remote: String?) {
        session.settingsStore.read = { Outcome.Success(remote) }
    }

    /** The document that holds a model of [schema] trained at [trainedAtMillis] on [rows] impressions. */
    private fun document(
        rows: Int,
        trainedAtMillis: Long,
        schema: Int = 1,
        weights: Int = 11,
    ): String =
        """{"device_model":{"schema":$schema,"weights":${List(weights) { 1.0 }},""" +
            """"bias":0.2,"trained_at":$trainedAtMillis,"rows":$rows}}"""

    @Test
    fun `nothing is published unless sharing is on`() =
        runTest {
            sharing().publish(key, model())
            sharing().adopt(key)

            assertEquals(emptyList<String>(), session.settingsStore.calls)
        }

    @Test
    fun `a trained model is published under its own app`() =
        runTest {
            models.shared += key

            sharing().publish(key, model())

            assertEquals(listOf(PUBLISHED), session.settingsStore.calls)
        }

    @Test
    fun `turning sharing on publishes the model on the phone`() =
        runTest {
            val sharing = sharing()
            models.saved[key] = model()

            assertEquals(Outcome.Success(Unit), sharing.setShared(key, true))

            assertEquals(true, sharing.isShared(key))
            assertEquals(listOf(PUBLISHED), session.settingsStore.calls)
        }

    @Test
    fun `turning sharing on without a model sends nothing`() =
        runTest {
            assertEquals(Outcome.Success(Unit), sharing().setShared(key, true))

            assertEquals(setOf(key), models.shared)
            assertEquals(emptyList<String>(), session.settingsStore.calls)
        }

    @Test
    fun `a newer model trained on more impressions is adopted`() =
        runTest {
            models.shared += key
            models.saved[key] = model(rows = 200, trainedAtMillis = 10)
            serve(document(rows = 300, trainedAtMillis = 20))

            sharing().adopt(key)

            assertEquals(300, models.saved[key]?.rows)
            assertEquals(listOf("read wired-droid-ranking"), session.settingsStore.calls)
        }

    @Test
    fun `a phone without a model takes the server's`() =
        runTest {
            models.shared += key
            serve(document(rows = 300, trainedAtMillis = 20))

            sharing().adopt(key)

            assertEquals(20L, models.saved[key]?.trainedAtMillis)
        }

    @Test
    fun `an older or smaller model is not`() =
        runTest {
            models.shared += key
            val local = model(rows = 200, trainedAtMillis = 10)
            models.saved[key] = local

            listOf(document(rows = 300, trainedAtMillis = 10), document(rows = 200, trainedAtMillis = 20))
                .forEach { remote ->
                    serve(remote)
                    sharing().adopt(key)
                }

            assertEquals(local, models.saved[key])
        }

    @Test
    fun `a model of another schema is not adopted`() =
        runTest {
            models.shared += key

            serve(document(rows = 300, trainedAtMillis = 20, schema = 2))
            sharing().adopt(key)
            serve(document(rows = 300, trainedAtMillis = 20, weights = 3))
            sharing().adopt(key)

            assertNull(models.saved[key])
        }

    @Test
    fun `a broken or missing remote model is ignored`() =
        runTest {
            models.shared += key

            listOf(null, "{", "[]", "{}", """{"device_model":null}""", """{"device_model":{}}""").forEach { remote ->
                serve(remote)
                sharing().adopt(key)
            }
            session.settingsStore.read = { Outcome.Failure(SessionError.NotFound) }
            sharing().adopt(key)

            assertNull(models.saved[key])
        }

    @Test
    fun `turning sharing off deletes the server's copy`() =
        runTest {
            models.shared += key

            assertEquals(Outcome.Success(Unit), sharing().setShared(key, false))

            assertEquals(emptySet(), models.shared.toSet())
            assertEquals(listOf(DELETED), session.settingsStore.calls)
        }

    @Test
    fun `a refused delete is answered and sharing stays off`() =
        runTest {
            models.shared += key
            session.settingsStore.write = { _, _ -> Outcome.Failure(SessionError.Forbidden) }

            assertEquals(Outcome.Failure(SessionError.Forbidden), sharing().setShared(key, false))

            assertEquals(emptySet(), models.shared.toSet())
        }

    @Test
    fun `without a settings store nothing leaves the phone`() =
        runTest {
            val plain = FakeAccountSession(key, Capabilities.NONE)
            models.saved[key] = model()

            listOf(plain, null).forEach { current ->
                val sharing = sharing(current)
                assertEquals(Outcome.Success(Unit), sharing.setShared(key, true))
                sharing.publish(key, model())
                sharing.adopt(key)
                assertEquals(Outcome.Success(Unit), sharing.setShared(key, false))
            }

            assertEquals(emptyList<String>(), plain.settingsStore.calls)
        }
}
