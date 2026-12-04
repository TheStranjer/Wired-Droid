package zone.thewired.droid.core.database

import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import zone.thewired.droid.core.testing.FailureDiagnostics
import javax.inject.Inject
import kotlin.test.Test
import kotlin.test.assertNull

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class DatabaseInjectionTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @get:Rule
    val diagnostics = FailureDiagnostics()

    @Inject
    lateinit var database: WiredDatabase

    @Inject
    lateinit var dao: TimelineDao

    @Before
    fun setUp() {
        hilt.inject()
    }

    @After
    fun close() {
        database.close()
    }

    @Test
    fun `hilt provides a dao over an empty cache`() =
        runTest {
            assertNull(dao.cursor("a", "home"))
        }
}
