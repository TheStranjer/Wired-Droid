package zone.thewired.droid.core.data.timeline

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class PlaceJumpsTest {
    private val key = SampleData.accountKey()
    private val other = key.copy(userId = "2")
    private val jumps = PlaceJumps()
    private val jump = PlaceJump(account = key, entryId = "5", version = 2)

    /** Collects the jumps of [account] from now on; the list grows as they are taken. */
    private fun TestScope.taken(account: AccountKey): List<PlaceJump> {
        val taken = mutableListOf<PlaceJump>()
        backgroundScope.launch { jumps.forAccount(account).collect { taken += it } }
        runCurrent()
        return taken
    }

    @Test
    fun `a jump waits for its account's screen and is taken once`() =
        runTest {
            jumps.request(jump)
            val elsewhere = taken(other)
            val first = taken(key)
            val second = taken(key)
            assertEquals(emptyList(), elsewhere)
            assertEquals(listOf(jump), first)
            assertEquals(emptyList(), second)
        }

    @Test
    fun `the same place can be asked for again once taken`() =
        runTest {
            val first = taken(key)
            jumps.request(jump)
            runCurrent()
            jumps.request(jump)
            runCurrent()
            assertEquals(listOf(jump, jump), first)
        }
}
