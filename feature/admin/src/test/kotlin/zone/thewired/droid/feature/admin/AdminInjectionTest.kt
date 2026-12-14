package zone.thewired.droid.feature.admin

import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.signin.RedirectUri
import zone.thewired.droid.core.data.signin.SignInCoordinator
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.ProtocolRegistry
import zone.thewired.droid.core.protocol.admin.AdminReportState
import zone.thewired.droid.core.protocol.admin.AdminUserQuery
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.admin.announcements.AnnouncementEditorUiState
import zone.thewired.droid.feature.admin.announcements.AnnouncementEditorViewModel
import zone.thewired.droid.feature.admin.announcements.AnnouncementsUiState
import zone.thewired.droid.feature.admin.announcements.AnnouncementsViewModel
import zone.thewired.droid.feature.admin.config.ConfigViewModel
import zone.thewired.droid.feature.admin.connected.ConnectedStatusViewModel
import zone.thewired.droid.feature.admin.emoji.AdminFileReader
import zone.thewired.droid.feature.admin.emoji.EmojiPackViewModel
import zone.thewired.droid.feature.admin.emoji.EmojiPacksUiState
import zone.thewired.droid.feature.admin.emoji.EmojiPacksViewModel
import zone.thewired.droid.feature.admin.emoji.EmojiRemoteUiState
import zone.thewired.droid.feature.admin.emoji.EmojiRemoteViewModel
import zone.thewired.droid.feature.admin.frontends.FrontendsViewModel
import zone.thewired.droid.feature.admin.log.ModerationLogViewModel
import zone.thewired.droid.feature.admin.relays.RelaysViewModel
import zone.thewired.droid.feature.admin.reports.ReportViewModel
import zone.thewired.droid.feature.admin.reports.ReportsViewModel
import zone.thewired.droid.feature.admin.stats.StatsViewModel
import zone.thewired.droid.feature.admin.users.UserViewModel
import zone.thewired.droid.feature.admin.users.UsersViewModel
import java.time.ZoneId
import javax.inject.Inject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock

/** Tests that Hilt can provide what the admin view models ask for. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class AdminInjectionTest {
    /** Builds the Hilt component for the test. */
    @get:Rule
    val hilt = HiltAndroidRule(this)

    /** The sessions Hilt provides. */
    @Inject
    lateinit var sessions: SessionProvider

    /** The log Hilt provides. */
    @Inject
    lateinit var log: LogSink

    /** The file reader Hilt provides. */
    @Inject
    lateinit var fileReader: AdminFileReader

    /** The time zone Hilt provides. */
    @Inject
    lateinit var zone: ZoneId

    /** The clock Hilt provides. */
    @Inject
    lateinit var clock: Clock

    /** The accounts Hilt provides. */
    @Inject
    lateinit var accounts: AccountRepository

    /** The sign-in coordinator Hilt provides. */
    @Inject
    lateinit var coordinator: SignInCoordinator

    /** Fills in the injected properties. */
    @Before
    fun setUp() {
        // The loads stay queued, so each view model is still loading when the test looks.
        Dispatchers.setMain(StandardTestDispatcher())
        hilt.inject()
    }

    /** Puts the main dispatcher back. */
    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `hilt provides what the view models need`() {
        val account = SampleData.accountKey().storageKey
        val reports = ReportsViewModel(account = account, sessions = sessions, log = log)
        assertEquals(AdminReportState.Open, reports.filter.value)
        val report = ReportViewModel(account = account, reportId = "1", sessions = sessions, log = log)
        assertNull(report.state.value.report)
        val users = UsersViewModel(account = account, sessions = sessions, log = log)
        assertEquals(AdminUserQuery(), users.query.value)
        val user = UserViewModel(account = account, userId = "2", sessions = sessions, log = log)
        assertNull(user.state.value.detail)
        val config = ConfigViewModel(account = account, sessions = sessions, log = log)
        assertNull(config.state.value.snapshot)
        val emojiPacks = EmojiPacksViewModel(account = account, sessions = sessions, log = log)
        assertEquals(EmojiPacksUiState(), emojiPacks.state.value)
        val announcements = AnnouncementsViewModel(account = account, sessions = sessions, log = log)
        assertEquals(AnnouncementsUiState(), announcements.state.value)
    }

    @Test
    fun `hilt provides what the admin access view model needs`() {
        val viewModel = AdminAccessViewModel(accounts = accounts, coordinator = coordinator, log = log)
        assertEquals(AdminAccessUiState(), viewModel.state.value)
    }

    @Test
    fun `hilt provides what the emoji pack view model needs`() {
        val viewModel =
            EmojiPackViewModel(
                account = SampleData.accountKey().storageKey,
                packName = "blobs",
                sessions = sessions,
                reader = fileReader,
                log = log,
            )
        assertTrue(viewModel.state.value.isLoading)
    }

    @Test
    fun `hilt provides what the get-packs view model needs`() {
        val viewModel =
            EmojiRemoteViewModel(
                account = SampleData.accountKey().storageKey,
                sessions = sessions,
                reader = fileReader,
                log = log,
            )
        assertEquals(EmojiRemoteUiState(), viewModel.state.value)
    }

    @Test
    fun `hilt provides what the announcement editor view model needs`() {
        val viewModel =
            AnnouncementEditorViewModel(
                account = SampleData.accountKey().storageKey,
                announcementId = null,
                sessions = sessions,
                zone = zone,
                log = log,
            )
        assertEquals(AnnouncementEditorUiState(), viewModel.state.value)
        assertFalse(viewModel.isEditing)
    }

    @Test
    fun `hilt provides what the frontends view model needs`() {
        val viewModel =
            FrontendsViewModel(account = SampleData.accountKey().storageKey, sessions = sessions, log = log)
        assertTrue(viewModel.state.value.isLoading)
    }

    @Test
    fun `hilt provides what the relays view model needs`() {
        val viewModel =
            RelaysViewModel(account = SampleData.accountKey().storageKey, sessions = sessions, log = log)
        assertTrue(viewModel.state.value.isLoading)
    }

    @Test
    fun `hilt provides what the stats view model needs`() {
        val account = SampleData.accountKey().storageKey
        val viewModel = StatsViewModel(account = account, sessions = sessions, clock = clock, log = log)
        assertTrue(viewModel.state.value.isLoading)
    }

    @Test
    fun `hilt provides what the connected status view model needs`() {
        val account = SampleData.accountKey().storageKey
        val viewModel = ConnectedStatusViewModel(account = account, sessions = sessions, log = log)
        assertTrue(viewModel.state.value.isLoading)
    }

    @Test
    fun `hilt provides what the moderation log view model needs`() {
        val account = SampleData.accountKey().storageKey
        val viewModel = ModerationLogViewModel(account = account, sessions = sessions, log = log)
        assertNull(viewModel.search.value)
    }

    /**
     * What the app module provides and the library modules do not: the protocol registry, the log and the redirect
     * address.
     */
    @Module
    @InstallIn(SingletonComponent::class)
    object AppProvidedModule {
        /** A registry with no protocols. */
        @Provides
        fun registry(): ProtocolRegistry = ProtocolRegistry(emptySet())

        /** A log that keeps nothing. */
        @Provides
        fun logSink(): LogSink = LogSink { _, _, _ -> }

        /** The address the browser would return to. */
        @Provides
        @RedirectUri
        fun redirectUri(registry: ProtocolRegistry): String = "app://oauth/${registry.ids.size}"
    }
}
