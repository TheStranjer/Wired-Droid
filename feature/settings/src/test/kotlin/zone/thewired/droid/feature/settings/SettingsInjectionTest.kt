package zone.thewired.droid.feature.settings

import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.signout.AccountSignOut
import zone.thewired.droid.core.data.timeline.DefaultTimelines
import zone.thewired.droid.core.datastore.AppSettingsRepository
import zone.thewired.droid.core.logging.LogBuffer
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.ProtocolRegistry
import zone.thewired.droid.core.push.PushSwitch
import zone.thewired.droid.core.testing.mockHttpClient
import zone.thewired.droid.core.update.UpdateCoordinator
import zone.thewired.droid.core.update.UpdateEnvironment
import zone.thewired.droid.core.update.UpdateStatus
import zone.thewired.droid.feature.settings.SettingsTestDoubles.device
import zone.thewired.droid.feature.settings.SettingsTestDoubles.environment
import javax.inject.Inject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.time.Clock

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class SettingsInjectionTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject
    lateinit var repository: AppSettingsRepository

    @Inject
    lateinit var logBuffer: LogBuffer

    @Inject
    lateinit var accounts: AccountRepository

    @Inject
    lateinit var deviceInfo: DeviceInfo

    @Inject
    lateinit var push: PushSwitch

    @Inject
    lateinit var clock: Clock

    @Inject
    lateinit var signOuts: AccountSignOut

    @Inject
    lateinit var sessions: SessionProvider

    @Inject
    lateinit var updates: UpdateCoordinator

    @Inject
    lateinit var timelines: DefaultTimelines

    @Before
    fun setUp() {
        hilt.inject()
    }

    @Test
    fun `hilt provides what the accounts view model needs`() {
        val viewModel =
            AccountsViewModel(
                accounts = accounts,
                signOuts = signOuts,
                sessions = sessions,
                timelines = timelines,
                log = LogSink { _, _, _ -> },
            )
        val _ = assertNotNull(viewModel)
    }

    @Test
    fun `hilt provides everything the view model needs`() {
        val viewModel =
            SettingsViewModel(
                repository = repository,
                logBuffer = logBuffer,
                accounts = accounts,
                deviceInfo = deviceInfo,
                push = push,
                clock = clock,
                updates = updates,
            )
        assertEquals(UpdateStatus.Idle, viewModel.updateStatus.value)
        assertEquals(device, deviceInfo)
        assertEquals(emptyList(), logBuffer.entries)
        assertEquals("wired", viewModel.settings.value.themeId)
    }

    /**
     * What the app module provides and the library modules do not: the log buffer, the device, the HTTP
     * client and what the running copy is.
     */
    @Module
    @InstallIn(SingletonComponent::class)
    object AppProvidedModule {
        @Provides
        fun logBuffer(): LogBuffer = LogBuffer(capacity = 10, clock = Clock.System)

        @Provides
        fun deviceInfo(): DeviceInfo = device

        @Provides
        fun registry(): ProtocolRegistry = ProtocolRegistry(emptySet())

        @Provides
        fun logSink(): LogSink = LogSink { _, _, _ -> }

        @Provides
        fun httpClient(): HttpClient = mockHttpClient(emptyMap())

        @Provides
        fun updateEnvironment(): UpdateEnvironment = environment
    }
}
