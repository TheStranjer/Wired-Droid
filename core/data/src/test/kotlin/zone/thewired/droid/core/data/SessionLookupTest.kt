package zone.thewired.droid.core.data

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class SessionLookupTest {
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(key)
    private val asked = mutableListOf<AccountKey>()
    private val provider =
        SessionProvider { account ->
            asked += account
            session
        }

    @Test
    fun `opens the session of a stored key`() =
        runTest {
            assertSame(session, provider.sessionFor(key.storageKey))
            assertEquals(listOf(key), asked)
        }

    @Test
    fun `answers null for a malformed key without asking`() =
        runTest {
            assertNull(provider.sessionFor("nonsense"))
            assertEquals(emptyList(), asked)
        }
}
