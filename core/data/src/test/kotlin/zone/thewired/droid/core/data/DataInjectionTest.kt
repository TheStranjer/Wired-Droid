package zone.thewired.droid.core.data

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import zone.thewired.droid.core.data.TestDoubles.FakeAdapter
import zone.thewired.droid.core.data.TestDoubles.account
import zone.thewired.droid.core.data.signin.CompleteResult
import zone.thewired.droid.core.data.signin.RedirectUri
import zone.thewired.droid.core.data.signin.SignInCoordinator
import zone.thewired.droid.core.protocol.ProtocolRegistry
import javax.inject.Inject
import kotlin.test.Test
import kotlin.test.assertEquals

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class DataInjectionTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject
    lateinit var repository: AccountRepository

    @Inject
    lateinit var provider: SessionProvider

    @Inject
    lateinit var coordinator: SignInCoordinator

    @Before
    fun setUp() {
        hilt.inject()
    }

    @Test
    fun `hilt provides a sign in coordinator with nothing pending`() =
        runTest {
            assertEquals(CompleteResult.NothingPending, coordinator.complete("app://oauth?code=c"))
        }

    @Test
    fun `hilt provides a repository and a provider that work together`() =
        runTest {
            val alice = account("1")
            repository.add(alice, "token-a")
            assertEquals(listOf(alice), repository.accounts.first())
            assertEquals(alice.key, provider.session(alice.key)?.account)
        }

    @Module
    @InstallIn(SingletonComponent::class)
    object RegistryModule {
        @Provides
        fun registry(): ProtocolRegistry = ProtocolRegistry(setOf(FakeAdapter()))

        @Provides
        @RedirectUri
        fun redirectUri(
            @ApplicationContext context: Context,
        ): String = "${context.packageName}://oauth"
    }
}
