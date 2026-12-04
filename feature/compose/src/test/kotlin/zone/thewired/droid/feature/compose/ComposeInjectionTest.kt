package zone.thewired.droid.feature.compose

import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.components.SingletonComponent
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.ProtocolRegistry
import zone.thewired.droid.core.testing.SampleData
import javax.inject.Inject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class ComposeInjectionTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject
    lateinit var dependencies: ComposeDependencies

    @Before
    fun setUp() {
        hilt.inject()
    }

    @Test
    fun `hilt provides what the view model needs`() {
        val viewModel =
            ComposeViewModel(
                account = SampleData.accountKey().storageKey,
                replyToId = null,
                quoteId = null,
                dependencies = dependencies,
                savedState = SavedStateHandle(),
            )
        assertEquals("", viewModel.state.value.text)
    }

    @Test
    fun `hilt provides what the drafts view model needs`() {
        val viewModel =
            DraftsViewModel(
                account = SampleData.accountKey().storageKey,
                drafts = dependencies.drafts,
                accounts = dependencies.accounts,
                log = dependencies.log,
            )
        assertEquals(emptyList(), viewModel.state.value.drafts)
    }

    @Test
    fun `hilt provides a reader that goes through the content resolver`() {
        assertIs<ContentResolverMediaReader>(dependencies.reader)
    }

    @Test
    fun `hilt provides a draft store`() {
        assertNotNull(dependencies.drafts)
    }

    /** What the app module provides and the library modules do not: the protocol registry and the log. */
    @Module
    @InstallIn(SingletonComponent::class)
    object AppProvidedModule {
        @Provides
        fun registry(): ProtocolRegistry = ProtocolRegistry(emptySet())

        @Provides
        fun logSink(): LogSink = LogSink { _, _, _ -> }
    }
}
