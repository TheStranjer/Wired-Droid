package zone.thewired.droid.core.data

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.data.TestDoubles.FakeAdapter
import zone.thewired.droid.core.data.TestDoubles.MemoryAccountRepository
import zone.thewired.droid.core.data.TestDoubles.RecordingTokenStore
import zone.thewired.droid.core.data.TestDoubles.account
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.ProtocolRegistry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame

class DefaultSessionProviderTest {
    private val adapter = FakeAdapter("proto")
    private val tokens = RecordingTokenStore()
    private val accounts = MemoryAccountRepository()
    private val provider = DefaultSessionProvider(ProtocolRegistry(setOf(adapter)), tokens, accounts)
    private val alice = account("1")

    @Test
    fun `opens a session once and caches it`() =
        runTest {
            accounts.add(alice, "token-a")
            tokens.save(alice.key, "token-a")
            val first = provider.session(alice.key)
            val second = provider.session(alice.key)
            assertEquals(alice.key, first?.account)
            assertSame(first, second)
            assertEquals(1, adapter.opened)
            assertEquals("token-a", adapter.lastToken)
            assertEquals(alice.capabilities, adapter.lastCapabilities)
        }

    @Test
    fun `is null for an unknown account`() =
        runTest {
            tokens.save(alice.key, "token-a")
            assertNull(provider.session(alice.key))
            assertEquals(0, adapter.opened)
        }

    @Test
    fun `is null when the token is missing`() =
        runTest {
            accounts.add(alice, "token-a")
            assertNull(provider.session(alice.key))
            assertEquals(0, adapter.opened)
        }

    @Test
    fun `is null for an unknown protocol`() =
        runTest {
            val stranger = account("2", protocol = "other")
            accounts.add(stranger, "token-b")
            tokens.save(stranger.key, "token-b")
            assertNull(provider.session(stranger.key))
            assertEquals(0, adapter.opened)
        }

    @Test
    fun `reopens the session when the stored capabilities change`() =
        runTest {
            accounts.add(alice, "token-a")
            tokens.save(alice.key, "token-a")
            val first = provider.session(alice.key)
            val capabilities = Capabilities(setOf(Capability.Streaming))
            accounts.replace(alice.copy(capabilities = capabilities))
            val second = provider.session(alice.key)
            assertNotSame(first, second)
            assertEquals(2, adapter.opened)
            assertEquals(capabilities, adapter.lastCapabilities)
            assertSame(second, provider.session(alice.key))
            assertEquals(2, adapter.opened)
        }

    @Test
    fun `reopens the session when the token changes`() =
        runTest {
            accounts.add(alice, "token-a")
            tokens.save(alice.key, "token-a")
            val first = provider.session(alice.key)
            tokens.save(alice.key, "token-b")
            val second = provider.session(alice.key)
            assertNotSame(first, second)
            assertEquals(2, adapter.opened)
            assertEquals("token-b", adapter.lastToken)
            assertSame(second, provider.session(alice.key))
            assertEquals(2, adapter.opened)
        }

    @Test
    fun `forgets the kept session when the token is deleted`() =
        runTest {
            accounts.add(alice, "token-a")
            tokens.save(alice.key, "token-a")
            val first = provider.session(alice.key)
            tokens.delete(alice.key)
            assertNull(provider.session(alice.key))
            tokens.save(alice.key, "token-a")
            val reopened = provider.session(alice.key)
            assertNotSame(first, reopened)
            assertEquals(2, adapter.opened)
        }

    @Test
    fun `drops the session of a removed account`() =
        runTest {
            accounts.add(alice, "token-a")
            tokens.save(alice.key, "token-a")
            val first = provider.session(alice.key)
            accounts.remove(alice.key)
            assertNull(provider.session(alice.key))
            accounts.add(alice, "token-a")
            val reopened = provider.session(alice.key)
            assertNotSame(first, reopened)
            assertEquals(2, adapter.opened)
        }
}
