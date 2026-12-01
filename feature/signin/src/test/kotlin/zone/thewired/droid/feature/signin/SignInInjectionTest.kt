package zone.thewired.droid.feature.signin

import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import zone.thewired.droid.core.data.signin.BeginResult
import zone.thewired.droid.core.data.signin.RedirectUri
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.ProtocolRegistry
import javax.inject.Inject
import kotlin.test.Test
import kotlin.test.assertEquals

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class SignInInjectionTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject
    lateinit var starter: SignInStarter

    @Inject
    lateinit var log: LogSink

    @Before
    fun setUp() {
        hilt.inject()
    }

    @Test
    fun `hilt provides what the view model needs`() {
        val viewModel = SignInViewModel(starter, log, SavedStateHandle())
        assertEquals(SignInUiState(), viewModel.state.value)
    }

    @Test
    fun `hilt provides a starter that begins sign-ins through the coordinator`() =
        runTest {
            val result = starter.begin(ServerAddress("example.social"))
            assertEquals(BeginResult.Unsupported(emptyList()), result)
        }

    /** What the app module provides and the library modules do not: the registry and the redirect address. */
    @Module
    @InstallIn(SingletonComponent::class)
    object AppProvidedModule {
        @Provides
        fun registry(): ProtocolRegistry = ProtocolRegistry(emptySet())

        @Provides
        fun logSink(): LogSink = LogSink { _, _, _ -> }

        @Provides
        @RedirectUri
        fun redirectUri(registry: ProtocolRegistry): String = "app://oauth/${registry.ids.size}"
    }
}
