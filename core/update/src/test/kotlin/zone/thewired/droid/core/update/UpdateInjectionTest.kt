package zone.thewired.droid.core.update

import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import io.ktor.client.HttpClient
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.mockHttpClient
import javax.inject.Inject
import kotlin.test.Test
import kotlin.test.assertEquals

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class UpdateInjectionTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @get:Rule
    val diagnostics = FailureDiagnostics()

    @BindValue
    @JvmField
    val http: HttpClient = mockHttpClient(emptyMap())

    @BindValue
    @JvmField
    val log: LogSink = diagnostics.log

    @BindValue
    @JvmField
    val environment: UpdateEnvironment =
        UpdateEnvironment(
            packageName = "zone.thewired.droid",
            versionCode = 1_000_000,
            versionName = "1.0.0",
            installerPackage = null,
        )

    @Inject
    lateinit var coordinator: UpdateCoordinator

    @Before
    fun setUp() {
        hilt.inject()
    }

    @Test
    fun `hilt provides a coordinator that is ready to check`() {
        assertEquals(UpdateStatus.Idle, coordinator.status.value)
    }
}
