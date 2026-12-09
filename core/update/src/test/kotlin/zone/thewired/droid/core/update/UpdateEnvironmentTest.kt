package zone.thewired.droid.core.update

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class UpdateEnvironmentTest {
    private fun environment(
        packageName: String = "zone.thewired.droid",
        installer: String? = null,
    ) = UpdateEnvironment(
        packageName = packageName,
        versionCode = 1_000_000,
        versionName = "1.0.0",
        installerPackage = installer,
    )

    @Test
    fun `the release build with no known installer may update`() {
        assertNull(environment().blocker())
    }

    @Test
    fun `the debug build is another build`() {
        assertEquals(UpdateBlocker.OtherBuild, environment(packageName = "zone.thewired.droid.debug").blocker())
    }

    @Test
    fun `each store installer blocks the update`() {
        val stores =
            listOf(
                "org.fdroid.fdroid",
                "org.fdroid.basic",
                "com.looker.droidify",
                "com.machiav3lli.fdroid",
                "dev.imranr.obtainium",
                "dev.imranr.obtainium.fdroid",
            )
        stores.forEach { store ->
            assertEquals(UpdateBlocker.StoreInstall, environment(installer = store).blocker(), store)
        }
    }

    @Test
    fun `an installer that is not an update manager does not block`() {
        assertNull(environment(installer = "com.android.vending").blocker())
    }
}
