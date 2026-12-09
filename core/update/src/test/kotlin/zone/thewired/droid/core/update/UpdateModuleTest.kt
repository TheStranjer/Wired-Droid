package zone.thewired.droid.core.update

import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.mockHttpClient
import kotlin.test.Test
import kotlin.test.assertEquals

class UpdateModuleTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    @Test
    fun `provides a lookup that asks the client`() =
        runTest {
            val lookup = UpdateModule.releaseLookup(http = mockHttpClient(emptyMap()), log = diagnostics.log)
            assertEquals(ReleaseLookupResult.Failed(LookupFailure.Refused), lookup.latest())
        }
}
