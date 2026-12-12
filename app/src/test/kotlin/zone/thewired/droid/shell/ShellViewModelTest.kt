package zone.thewired.droid.shell

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.AccountsTestDoubles.MemoryTokenStore
import zone.thewired.droid.TestDoubles.FakeAccountRepository
import zone.thewired.droid.TestDoubles.FakeSettingsRepository
import zone.thewired.droid.TestDoubles.account
import zone.thewired.droid.core.data.AccountAuthState
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.notifications.UnreadNotifications
import zone.thewired.droid.core.data.refresh.RefreshSignal
import zone.thewired.droid.core.data.refresh.RefreshSignals
import zone.thewired.droid.core.data.signout.AccountSignOut
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.datastore.AppSettings
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.ProtocolRegistry
import zone.thewired.droid.core.protocol.admin.StaffRole
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ShellViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val alice = account("1")
    private val bob = account("2")
    private val accounts = FakeAccountRepository(listOf(alice, bob))
    private val settings = FakeSettingsRepository()
    private val asked = mutableListOf<AccountKey>()
    private val sessionsByAccount = mutableMapOf<AccountKey, AccountSession>()
    private val wiredCat = CustomEmoji(shortcode = "wiredcat", url = "https://example.social/wiredcat.png")
    private val blobCat = CustomEmoji(shortcode = "blobcat", url = "https://example.social/blobcat.png")

    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val authState = AccountAuthState(diagnostics.log)
    private val signals = RefreshSignals(diagnostics.log)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.viewModel(): ShellViewModel {
        // Not recorded in [asked], which counts the view model's own session lookups.
        val unreadSessions = SessionProvider { key -> sessionsByAccount[key] }
        return ShellViewModel(
            accounts = accounts,
            settings = settings,
            loaders =
                AccountLoaders(
                    emojis =
                        AccountEmojis(
                            sessions =
                                SessionProvider { key ->
                                    asked += key
                                    sessionsByAccount[key]
                                },
                            log = diagnostics.log,
                        ),
                    staffRoles = AccountStaffRoles(sessions = unreadSessions, log = diagnostics.log),
                ),
            unread =
                UnreadNotifications(
                    sessions = unreadSessions,
                    hub = StreamHub(sessions = unreadSessions, scope = backgroundScope),
                    log = diagnostics.log,
                ),
            authState = authState,
            refreshSignals = signals,
            signOuts =
                AccountSignOut(
                    accounts = accounts,
                    sessions = unreadSessions,
                    tokens = MemoryTokenStore(),
                    registry = ProtocolRegistry(emptySet()),
                    steps = emptySet(),
                    scope = backgroundScope,
                    log = diagnostics.log,
                ),
        )
    }

    /** Collects every signal sent from now on; the list grows as signals arrive. */
    private fun TestScope.collectSignals(): List<RefreshSignal> {
        val sent = mutableListOf<RefreshSignal>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { signals.signals.collect { sent += it } }
        return sent
    }

    /** Gives [key]'s account a session whose server counts [count] unread notifications. */
    private fun answerUnread(
        key: AccountKey,
        count: Int,
    ) {
        val session = FakeAccountSession(account = key)
        session.notifications.unreadCount = { Outcome.Success(count) }
        sessionsByAccount[key] = session
    }

    /** How often the session of [key]'s account was asked for its unread count. */
    private fun unreadAsked(key: AccountKey): Int {
        val session = sessionsByAccount.getValue(key) as FakeAccountSession
        return session.notifications.calls.count { it == "unreadCount" }
    }

    /** Gives [key]'s account a session whose custom emoji are [answer]. */
    private fun answerEmojis(
        key: AccountKey,
        answer: Outcome<List<CustomEmoji>>,
    ) {
        val session = FakeAccountSession(account = key)
        session.emojis.customEmojis = { answer }
        sessionsByAccount[key] = session
    }

    /** Makes alice, the active account, an administrator of a server with an admin capability. */
    private fun signInStaff() {
        val staff = alice.copy(capabilities = Capabilities(setOf(Capability.AdminReports)))
        accounts.accounts.value = listOf(staff, bob)
        accounts.activeAccount.value = staff
        val session = FakeAccountSession(account = alice.key)
        session.admin.role = { Outcome.Success(StaffRole.ALL) }
        sessionsByAccount[alice.key] = session
    }

    /** Starts collecting the view model's state, as a screen would, and lets the first values arrive. */
    private fun TestScope.subscribe(viewModel: ShellViewModel) {
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
    }

    @Test
    fun `is loading with the default theme until the first values arrive`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            assertTrue(viewModel.state.value.isLoading)
            assertEquals(ThemeName.Wired, viewModel.state.value.themeName)
            assertTrue(
                viewModel.state.value.accounts
                    .isEmpty(),
            )
            assertNull(viewModel.state.value.active)
        }

    @Test
    fun `combines the accounts, the active account and the theme`() =
        runTest(dispatcher) {
            accounts.activeAccount.value = bob
            settings.current.value = AppSettings(themeId = "lain")
            val viewModel = viewModel()
            subscribe(viewModel)
            assertEquals(
                ShellUiState(
                    themeName = ThemeName.Lain,
                    accounts = listOf(alice, bob),
                    active = bob,
                    isLoading = false,
                ),
                viewModel.state.value,
            )
        }

    @Test
    fun `passes the text size on as a multiplier`() =
        runTest(dispatcher) {
            settings.current.value = AppSettings(textScalePercent = 150)
            val viewModel = viewModel()
            subscribe(viewModel)
            assertEquals(1.5f, viewModel.state.value.textScale)
        }

    @Test
    fun `stores a pinched text size snapped to a step`() =
        runTest(dispatcher) {
            viewModel().setTextScale(1.234f)
            runCurrent()
            assertEquals(125, settings.current.value.textScalePercent)
        }

    @Test
    fun `follows the active account`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            subscribe(viewModel)
            assertEquals(alice, viewModel.state.value.active)
            accounts.activeAccount.value = null
            runCurrent()
            assertNull(viewModel.state.value.active)
        }

    @Test
    fun `maps every theme id and falls back to the default for an unknown one`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            subscribe(viewModel)
            val expected =
                mapOf(
                    "wired" to ThemeName.Wired,
                    "lain" to ThemeName.Lain,
                    "bnet" to ThemeName.Bnet,
                    "no-such-theme" to ThemeName.Wired,
                    "" to ThemeName.Wired,
                )
            expected.forEach { (id, theme) ->
                settings.current.value = AppSettings(themeId = id)
                runCurrent()
                assertEquals(theme, viewModel.state.value.themeName, "theme id '$id'")
            }
        }

    @Test
    fun `switching to an account makes it active`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            viewModel.switchTo(bob.key)
            runCurrent()
            assertEquals(listOf(bob.key), accounts.activated)
        }

    @Test
    fun `announces a published post for the account`() =
        runTest(dispatcher) {
            val sent = collectSignals()
            val post = SampleData.post()
            viewModel().onPostPublished(alice.key.storageKey, post)
            assertEquals(listOf<RefreshSignal>(RefreshSignal.PostPublished(alice.key, post)), sent)
        }

    @Test
    fun `ignores a malformed account`() =
        runTest(dispatcher) {
            val sent = collectSignals()
            viewModel().onPostPublished("nonsense", SampleData.post())
            assertEquals(emptyList(), sent)
        }

    @Test
    fun `signing out removes the account`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            viewModel.signOut(alice.key)
            runCurrent()
            assertEquals(listOf(alice.key), accounts.removed)
        }

    @Test
    fun `loads the active account's custom emoji`() =
        runTest(dispatcher) {
            answerEmojis(alice.key, Outcome.Success(listOf(wiredCat, blobCat)))
            val viewModel = viewModel()
            subscribe(viewModel)
            assertEquals(listOf(wiredCat, blobCat), viewModel.state.value.customEmojis)
            assertEquals(listOf(alice.key), asked)
        }

    @Test
    fun `loads the new account's custom emoji when the active account changes`() =
        runTest(dispatcher) {
            answerEmojis(alice.key, Outcome.Success(listOf(wiredCat)))
            answerEmojis(bob.key, Outcome.Success(listOf(blobCat)))
            val viewModel = viewModel()
            subscribe(viewModel)
            assertEquals(listOf(wiredCat), viewModel.state.value.customEmojis)
            accounts.activeAccount.value = bob
            runCurrent()
            assertEquals(listOf(blobCat), viewModel.state.value.customEmojis)
            assertEquals(listOf(alice.key, bob.key), asked)
        }

    @Test
    fun `loads the emoji once per account`() =
        runTest(dispatcher) {
            answerEmojis(alice.key, Outcome.Success(listOf(wiredCat)))
            val viewModel = viewModel()
            subscribe(viewModel)
            settings.current.value = AppSettings(themeId = "lain")
            runCurrent()
            assertEquals(listOf(alice.key), asked)
        }

    @Test
    fun `a failed emoji load leaves an empty list`() =
        runTest(dispatcher) {
            answerEmojis(alice.key, Outcome.Failure(SessionError.NotFound))
            val viewModel = viewModel()
            subscribe(viewModel)
            assertTrue(
                viewModel.state.value.customEmojis
                    .isEmpty(),
            )
            assertFalse(viewModel.state.value.isLoading)
        }

    @Test
    fun `an account without a session has no emoji`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            subscribe(viewModel)
            assertTrue(
                viewModel.state.value.customEmojis
                    .isEmpty(),
            )
            assertEquals(listOf(alice.key), asked)
        }

    @Test
    fun `carries the active account's unread notifications`() =
        runTest(dispatcher) {
            answerUnread(alice.key, count = 3)
            val viewModel = viewModel()
            subscribe(viewModel)
            assertEquals(3, viewModel.state.value.unreadNotifications)
        }

    @Test
    fun `shows the other account's unread notifications after a switch`() =
        runTest(dispatcher) {
            answerUnread(alice.key, count = 3)
            answerUnread(bob.key, count = 7)
            val viewModel = viewModel()
            subscribe(viewModel)
            accounts.activeAccount.value = bob
            runCurrent()
            assertEquals(7, viewModel.state.value.unreadNotifications)
        }

    @Test
    fun `no active account has no unread notifications`() =
        runTest(dispatcher) {
            answerUnread(alice.key, count = 3)
            val viewModel = viewModel()
            subscribe(viewModel)
            accounts.activeAccount.value = null
            runCurrent()
            assertEquals(0, viewModel.state.value.unreadNotifications)
        }

    @Test
    fun `refreshing unread asks only the other accounts`() =
        runTest(dispatcher) {
            answerUnread(alice.key, count = 3)
            answerUnread(bob.key, count = 7)
            val viewModel = viewModel()
            subscribe(viewModel)
            viewModel.refreshUnread()
            runCurrent()
            assertEquals(mapOf(alice.key to 3, bob.key to 7), viewModel.state.value.unreadByAccount)
            assertEquals(1, unreadAsked(alice.key))
            assertEquals(1, unreadAsked(bob.key))
            assertTrue(diagnostics.log.entries.any { it.message == "unread refresh requested for 1 accounts" })
        }

    @Test
    fun `the other accounts' counts are unknown until refreshed`() =
        runTest(dispatcher) {
            answerUnread(alice.key, count = 3)
            answerUnread(bob.key, count = 7)
            val viewModel = viewModel()
            subscribe(viewModel)
            assertEquals(mapOf(alice.key to 3), viewModel.state.value.unreadByAccount)
        }

    @Test
    fun `names no signed-out account by default`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            subscribe(viewModel)
            assertNull(viewModel.state.value.signedOut)
        }

    @Test
    fun `names the active account when it must sign in again`() =
        runTest(dispatcher) {
            authState.onUnauthorized(bob.key)
            authState.onUnauthorized(alice.key)
            val viewModel = viewModel()
            subscribe(viewModel)
            assertEquals(alice, viewModel.state.value.signedOut)
        }

    @Test
    fun `names another flagged account when the active one is fine`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            subscribe(viewModel)
            authState.onUnauthorized(bob.key)
            runCurrent()
            assertEquals(bob, viewModel.state.value.signedOut)
            authState.clear(bob.key)
            runCurrent()
            assertNull(viewModel.state.value.signedOut)
        }

    @Test
    fun `loads the active staff account's role`() =
        runTest(dispatcher) {
            signInStaff()
            val viewModel = viewModel()
            subscribe(viewModel)
            assertEquals(StaffRole.ALL, viewModel.state.value.staffRole)
        }

    @Test
    fun `an ordinary account has no staff role`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            subscribe(viewModel)
            assertEquals(StaffRole.NONE, viewModel.state.value.staffRole)
        }

    @Test
    fun `a staff role is not carried over while the next account's role loads`() =
        runTest(dispatcher) {
            signInStaff()
            val session = FakeAccountSession(account = bob.key)
            session.admin.role = { awaitCancellation() }
            sessionsByAccount[bob.key] = session
            val viewModel = viewModel()
            subscribe(viewModel)
            accounts.activeAccount.value = bob.copy(capabilities = Capabilities(setOf(Capability.AdminReports)))
            runCurrent()
            assertEquals(
                bob.key,
                viewModel.state.value.active
                    ?.key,
            )
            assertEquals(StaffRole.NONE, viewModel.state.value.staffRole)
        }

    @Test
    fun `no active account asks for no session and clears the emoji`() =
        runTest(dispatcher) {
            answerEmojis(alice.key, Outcome.Success(listOf(wiredCat)))
            val viewModel = viewModel()
            subscribe(viewModel)
            accounts.activeAccount.value = null
            runCurrent()
            assertTrue(
                viewModel.state.value.customEmojis
                    .isEmpty(),
            )
            assertEquals(listOf(alice.key), asked)
        }
}
