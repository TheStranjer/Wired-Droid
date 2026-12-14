package zone.thewired.droid.core.data.sync

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.data.AccountServerUpdates
import zone.thewired.droid.core.data.AppBuild
import zone.thewired.droid.core.data.TestDoubles.FakeAdapter
import zone.thewired.droid.core.data.TestDoubles.MemoryAccountRepository
import zone.thewired.droid.core.data.TestDoubles.account
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.ProtocolId
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.Detection
import zone.thewired.droid.core.protocol.ProtocolRegistry
import zone.thewired.droid.core.protocol.ServerLimits
import zone.thewired.droid.core.protocol.ServerSoftware
import zone.thewired.droid.core.testing.FailureDiagnostics
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ServerRefreshTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val adapter = FakeAdapter("proto")
    private val accounts = MemoryAccountRepository()
    private val updates = RecordingUpdates()
    private val alice = account("1")
    private val capabilities = Capabilities(setOf(Capability.Streaming))
    private val limits = alice.limits.copy(maxCharacters = 5_000)

    private data class Update(
        val key: AccountKey,
        val capabilities: Capabilities,
        val limits: ServerLimits,
        val checkedAt: Instant,
        val checkedBy: Int,
    )

    private class RecordingUpdates : AccountServerUpdates {
        val calls = mutableListOf<Update>()

        override suspend fun updateServer(
            key: AccountKey,
            capabilities: Capabilities,
            limits: ServerLimits,
            checkedAt: Instant,
            checkedBy: Int,
        ) {
            calls +=
                Update(
                    key = key,
                    capabilities = capabilities,
                    limits = limits,
                    checkedAt = checkedAt,
                    checkedBy = checkedBy,
                )
        }
    }

    private fun TestScope.virtualClock(): Clock =
        object : Clock {
            override fun now(): Instant = Instant.fromEpochMilliseconds(testScheduler.currentTime)
        }

    private fun TestScope.refresh(): ServerRefresh =
        ServerRefresh(
            registry = ProtocolRegistry(setOf(adapter)),
            accounts = accounts,
            updates = updates,
            clock = virtualClock(),
            build = AppBuild(versionCode = 7),
            scope = backgroundScope,
            log = diagnostics.log,
        )

    private fun supported(protocol: ProtocolId = ProtocolId("proto")): Detection =
        Detection.Supported(
            protocol = protocol,
            server = alice.key.server,
            software = ServerSoftware(name = "software", version = "1.0.0"),
            capabilities = capabilities,
            limits = limits,
        )

    @Test
    fun `checks a never-checked account at start and stores what it found`() =
        runTest {
            accounts.add(alice, "token-a")
            adapter.detected = supported()
            refresh().start()
            runCurrent()
            val expected =
                Update(
                    key = alice.key,
                    capabilities = capabilities,
                    limits = limits,
                    checkedAt = Instant.fromEpochMilliseconds(currentTime),
                    checkedBy = 7,
                )
            assertEquals(listOf(expected), updates.calls)
        }

    @Test
    fun `skips an account checked less than a day ago`() =
        runTest {
            accounts.add(alice.copy(serverCheckedAt = virtualClock().now(), serverCheckedBy = 7), "token-a")
            refresh().start()
            runCurrent()
            assertEquals(0, adapter.detections)
            advanceTimeBy(24.hours)
            runCurrent()
            assertEquals(1, adapter.detections)
        }

    @Test
    fun `checks an account a different app version checked, even within a day`() =
        runTest {
            val checkedAt = virtualClock().now() - 1.hours
            accounts.add(alice.copy(serverCheckedAt = checkedAt, serverCheckedBy = 6), "token-a")
            adapter.detected = supported()
            refresh().start()
            runCurrent()
            assertEquals(listOf(7), updates.calls.map { it.checkedBy })
        }

    @Test
    fun `checks an account whose checking version is unknown, even within a day`() =
        runTest {
            accounts.add(alice.copy(serverCheckedAt = virtualClock().now(), serverCheckedBy = null), "token-a")
            adapter.detected = supported()
            refresh().start()
            runCurrent()
            assertEquals(1, updates.calls.size)
        }

    @Test
    fun `checks an account the same version checked a day ago`() =
        runTest {
            val checkedAt = virtualClock().now() - 24.hours
            accounts.add(alice.copy(serverCheckedAt = checkedAt, serverCheckedBy = 7), "token-a")
            adapter.detected = supported()
            refresh().start()
            runCurrent()
            assertEquals(1, updates.calls.size)
        }

    @Test
    fun `keeps what is stored when the server cannot be reached and tries again an hour later`() =
        runTest {
            accounts.add(alice, "token-a")
            refresh().start()
            runCurrent()
            assertEquals(emptyList(), updates.calls)
            assertEquals(1, adapter.detections)
            advanceTimeBy(1.hours)
            runCurrent()
            assertEquals(2, adapter.detections)
        }

    @Test
    fun `ignores a detection for another protocol`() =
        runTest {
            accounts.add(alice, "token-a")
            adapter.detected = supported(ProtocolId("other"))
            refresh().start()
            runCurrent()
            assertEquals(1, adapter.detections)
            assertEquals(emptyList(), updates.calls)
        }

    @Test
    fun `starting twice starts one loop`() =
        runTest {
            accounts.add(alice, "token-a")
            val refresh = refresh()
            refresh.start()
            refresh.start()
            runCurrent()
            assertEquals(1, adapter.detections)
            assertTrue(refresh.isStarted)
        }
}
