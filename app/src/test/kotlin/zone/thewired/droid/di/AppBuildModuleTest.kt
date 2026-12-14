package zone.thewired.droid.di

import zone.thewired.droid.BuildConfig
import kotlin.test.Test
import kotlin.test.assertEquals

class AppBuildModuleTest {
    @Test
    fun `provides the version code of this build`() {
        assertEquals(BuildConfig.VERSION_CODE, AppBuildModule.appBuild().versionCode)
    }
}
