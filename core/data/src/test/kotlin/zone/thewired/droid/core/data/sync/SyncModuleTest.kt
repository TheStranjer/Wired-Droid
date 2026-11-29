package zone.thewired.droid.core.data.sync

import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.data.sync.SyncDoubles.Harness
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

class SyncModuleTest {
    @Test
    fun `provides a live application scope and the system clock`() {
        val scope = SyncModule.applicationScope()
        assertTrue(scope.isActive)
        scope.cancel()
        val before = Clock.System.now()
        assertTrue(SyncModule.clock().now() - before < 1.minutes)
    }

    @Test
    fun `provides a sync that has not started`() =
        runTest {
            val harness = Harness(this)
            val sync =
                SyncModule.settingsSync(
                    settings = harness.settings,
                    accounts = harness.accounts,
                    sessions = { null },
                    clock = Clock.System,
                    scope = backgroundScope,
                )
            assertFalse(sync.isStarted)
        }
}
