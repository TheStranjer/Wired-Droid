package zone.thewired.droid.core.data.ranking

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.data.TestDoubles
import zone.thewired.droid.core.data.connected.ConnectedPreferencesRepository
import zone.thewired.droid.core.data.ranking.RankingDoubles.MemoryModels
import zone.thewired.droid.core.database.learning.DeviceImpressionEntity
import zone.thewired.droid.core.database.learning.DeviceLearningDatabase
import zone.thewired.droid.core.database.learning.encodeFeatures
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import zone.thewired.droid.core.protocol.session.ConnectedPreferences
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.ranking.FeatureSchema
import zone.thewired.droid.core.ranking.PersonalModel
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.session.FakeDiscoveryApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** Tests when [DeviceTrainer] trains, on what, and what it keeps. */
@RunWith(AndroidJUnit4::class)
class DeviceTrainerTest {
    /** Prints the breadcrumbs of a failed test. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** The signed-in account. */
    private val account = TestDoubles.account("1")

    /** Its key. */
    private val key = account.key

    /** The session of the account. */
    private val session = FakeAccountSession(key, Capabilities(setOf(Capability.SettingsStore)))

    /** The account list. */
    private val accounts = TestDoubles.MemoryAccountRepository()

    /** The Connected preferences read so far. */
    private val connected = ConnectedPreferencesRepository(SessionProvider { session }, diagnostics.log)

    /** The trained models. */
    private val models = MemoryModels()

    /** The time the trainer reads. */
    private val clock = TestClock()

    /** The parent of every training run. */
    private val runs = SupervisorJob()

    /** An in-memory learning database. */
    private lateinit var database: DeviceLearningDatabase

    /** Opens an empty database. */
    @Before
    fun open() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, DeviceLearningDatabase::class.java).build()
    }

    /** Closes the database. */
    @After
    fun close() {
        database.close()
    }

    @Test
    fun `trains a device-ranking account with enough impressions`() =
        runTest {
            signIn(ConnectedConsent.Device)
            serve(rows())

            train(trainer())

            assertEquals(300, models.saved[key]?.rows)
            assertEquals(clock.now.toEpochMilliseconds(), models.saved[key]?.trainedAtMillis)
        }

    @Test
    fun `a shared account publishes its new model`() =
        runTest {
            signIn(ConnectedConsent.Device)
            serve(rows())
            val store = sharingStore()
            store.setShared(key, true)
            session.settingsStore.read = { Outcome.Success(null) }
            session.settingsStore.write = { _, _ -> Outcome.Success(Unit) }

            train(trainer(store = store))

            assertTrue(store.isShared(key))
            assertEquals(300, models.saved[key]?.rows)
            val calls = session.settingsStore.calls
            assertEquals("read wired-droid-ranking", calls.first())
            assertTrue(calls.last().startsWith("""write wired-droid-ranking {"device_model":{"schema":1,"""))
        }

    @Test
    fun `skips accounts with another consent`() =
        runTest {
            signIn(ConnectedConsent.Learning)
            serve(rows())

            train(trainer())

            assertNull(models.saved[key])
        }

    @Test
    fun `asks the server for a consent it does not know yet`() =
        runTest {
            signIn(ConnectedConsent.Device)
            serve(rows())

            train(trainer())

            assertEquals(listOf("connectedPreferences"), discovery().calls)
            assertEquals(300, models.saved[key]?.rows)
        }

    @Test
    fun `uses the consent it already knows`() =
        runTest {
            signIn(ConnectedConsent.Device)
            val _ = connected.refresh(key)
            serve(rows())

            train(trainer())

            assertEquals(listOf("connectedPreferences"), discovery().calls)
            assertEquals(300, models.saved[key]?.rows)
        }

    @Test
    fun `skips an account whose consent cannot be read`() =
        runTest {
            signIn(ConnectedConsent.Device)
            discovery().connectedPreferences = { Outcome.Failure(SessionError.NotFound) }
            serve(rows())

            train(trainer())

            assertNull(models.saved[key])
        }

    @Test
    fun `does not train again within a day`() =
        runTest {
            signIn(ConnectedConsent.Device)
            serve(rows())
            val trainer = trainer()
            train(trainer)
            val first = models.saved[key]
            assertEquals(300, first?.rows)
            clock.now += 23.hours

            train(trainer)

            assertEquals(first, models.saved[key])
        }

    @Test
    fun `trains again after a day`() =
        runTest {
            signIn(ConnectedConsent.Device)
            serve(rows().map { it.copy(dwellMillis = 0, isEngaged = it.dwellMillis >= 5_000) })
            val trainer = trainer()
            train(trainer)
            clock.now += 24.hours

            train(trainer)

            assertEquals(clock.now.toEpochMilliseconds(), models.saved[key]?.trainedAtMillis)
        }

    @Test
    fun `too few impressions keep the old model`() =
        runTest {
            signIn(ConnectedConsent.Device)
            val old = PersonalModel(schema = 1, weights = listOf(1.0), bias = 0.0, trainedAtMillis = 0, rows = 250)
            models.saved[key] = old
            serve(rows().take(199))

            train(trainer())

            assertEquals(old, models.saved[key])
        }

    @Test
    fun `rows of another schema or with broken features are left out`() =
        runTest {
            signIn(ConnectedConsent.Device)
            val good = rows()
            val bad = good.first()
            serve(
                good +
                    bad.copy(postId = "old", schema = FeatureSchema.VERSION + 1) +
                    bad.copy(postId = "broken", features = "[1,") +
                    bad.copy(postId = "short", features = "[1.0]"),
            )

            train(trainer())

            assertEquals(300, models.saved[key]?.rows)
        }

    @Test
    fun `numbers too large to train on keep no model`() =
        runTest {
            signIn(ConnectedConsent.Device)
            val huge = encodeFeatures(List(FeatureSchema.NAMES.size) { Double.MAX_VALUE })
            serve(rows().map { it.copy(features = huge) })

            train(trainer())

            assertNull(models.saved[key])
        }

    @Test
    fun `prunes impressions older than thirty days first`() =
        runTest {
            val recent = row(index = 1, isLookedAt = false)
            val old = recent.copy(postId = "old", servedAtMillis = (clock.now - 31.days).toEpochMilliseconds())
            serve(listOf(old, recent))

            train(trainer())

            assertEquals(listOf(recent), database.deviceImpressionDao().rowsSince(key.storageKey, 0))
        }

    @Test
    fun `a second request while training does nothing`() =
        runTest {
            var reads = 0
            val started = CompletableDeferred<Unit>()
            val gate = CompletableDeferred<Unit>()
            val gated =
                object : AccountRepository by accounts {
                    override val accounts: Flow<List<StoredAccount>> =
                        flow {
                            reads++
                            started.complete(Unit)
                            gate.await()
                            emit(emptyList())
                        }
                }
            val trainer = trainer(gated)

            trainer.trainIfDue()
            started.await()
            trainer.trainIfDue()
            gate.complete(Unit)
            awaitRuns()
            assertEquals(1, reads)

            train(trainer)
            assertEquals(2, reads)
        }

    /** The app's model store: [models], with shared ones carried through the account's settings store. */
    private fun sharingStore(): PersonalModelStore =
        PersonalModelModule.personalModelStore(
            local = models,
            sharing = ModelSharing(SessionProvider { session }, models, diagnostics.log),
        )

    /** The trainer under test, over the accounts of [repository] and the models of [store], in the background. */
    private fun TestScope.trainer(
        repository: AccountRepository = accounts,
        store: PersonalModelStore = models,
    ): DeviceTrainer =
        DeviceTrainer(
            accounts = repository,
            connected = connected,
            impressions = database.deviceImpressionDao(),
            models = store,
            clock = clock,
            scope = CoroutineScope(backgroundScope.coroutineContext + runs),
            log = diagnostics.log,
        )

    /** Asks [trainer] to train and waits until it is done. */
    private suspend fun train(trainer: DeviceTrainer) {
        trainer.trainIfDue()
        awaitRuns()
    }

    /** Waits until every training run has ended. */
    private suspend fun awaitRuns() {
        runs.children.toList().forEach { it.join() }
    }

    /** Signs the account in, its server answering that the reader chose [consent]. */
    private suspend fun signIn(consent: ConnectedConsent) {
        accounts.add(account = account, token = "token")
        discovery().connectedPreferences = { Outcome.Success(ConnectedPreferences(consent = consent)) }
    }

    /** The fake discovery calls of the account. */
    private fun discovery(): FakeDiscoveryApi = session.discovery

    /** Stores [rows] as served to the reader. */
    private suspend fun serve(rows: List<DeviceImpressionEntity>) {
        database.deviceImpressionDao().insertServed(rows)
    }

    /** 300 impressions, every fifth of them looked at long enough to count as engaged with. */
    private fun rows(): List<DeviceImpressionEntity> = List(300) { row(index = it, isLookedAt = it % 5 == 0) }

    /** The impression number [index], looked at for 5 s when [isLookedAt], else just under. */
    private fun row(
        index: Int,
        isLookedAt: Boolean,
    ): DeviceImpressionEntity =
        DeviceImpressionEntity(
            account = key.storageKey,
            postId = "$index",
            servedAtMillis = clock.now.toEpochMilliseconds() - index,
            features = encodeFeatures(List(FeatureSchema.NAMES.size) { 0.5 }),
            schema = FeatureSchema.VERSION,
            serverScore = 0.5,
            isExploration = false,
            dwellMillis = if (isLookedAt) 5_000 else 4_999,
        )

    /** A clock that moves only when a test moves it. */
    private class TestClock : Clock {
        /** The time it shows. */
        var now: Instant = Instant.fromEpochSeconds(1_700_000_000)

        override fun now(): Instant = now
    }
}
