package zone.thewired.droid.shell

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.TestDoubles.FakeAccountRepository
import zone.thewired.droid.TestDoubles.FakeSettingsRepository
import zone.thewired.droid.TestDoubles.account
import zone.thewired.droid.core.data.emoji.RecentEmoji
import zone.thewired.droid.core.datastore.AppSettings
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.ui.emoji.EmojiChoice
import zone.thewired.droid.shell.ShellViewModelDoubles.shellViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** What [ShellViewModel] holds of the active account's custom and recent emoji. */
@OptIn(ExperimentalCoroutinesApi::class)
class ShellViewModelEmojiTest {
    private val dispatcher = StandardTestDispatcher()
    private val alice = account("1")
    private val bob = account("2")
    private val accounts = FakeAccountRepository(listOf(alice, bob))
    private val settings = FakeSettingsRepository()
    private val asked = mutableListOf<AccountKey>()
    private val sessionsByAccount = mutableMapOf<AccountKey, AccountSession>()
    private val recents = ShellViewModelDoubles.MemoryRecentEmojis()
    private val wiredCat = CustomEmoji(shortcode = "wiredcat", url = "https://example.social/wiredcat.png")
    private val blobCat = CustomEmoji(shortcode = "blobcat", url = "https://example.social/blobcat.png")

    @get:Rule
    val diagnostics = FailureDiagnostics()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.viewModel(): ShellViewModel =
        shellViewModel(
            ShellViewModelDoubles.Fakes(
                accounts = accounts,
                log = diagnostics.log,
                sessions = sessionsByAccount,
                settings = settings,
                recents = recents,
                asked = asked,
            ),
        )

    /** Gives [key]'s account a session whose custom emoji are [answer]. */
    private fun answerEmojis(
        key: AccountKey,
        answer: Outcome<List<CustomEmoji>>,
    ) {
        val session = FakeAccountSession(account = key)
        session.emojis.customEmojis = { answer }
        sessionsByAccount[key] = session
    }

    /** The session lookups that loading [keys] makes: one for the server's custom emoji, one for the remote ones. */
    private fun lookups(vararg keys: AccountKey): List<AccountKey> = keys.flatMap { listOf(it, it) }

    /** Starts collecting the view model's state, as a screen would, and lets the first values arrive. */
    private fun TestScope.subscribe(viewModel: ShellViewModel) {
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
    }

    @Test
    fun `loads the active account's custom emoji`() =
        runTest(dispatcher) {
            answerEmojis(alice.key, Outcome.Success(listOf(wiredCat, blobCat)))
            val viewModel = viewModel()
            subscribe(viewModel)
            assertEquals(listOf(wiredCat, blobCat), viewModel.state.value.customEmojis)
            assertEquals(lookups(alice.key), asked)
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
            assertEquals(lookups(alice.key, bob.key), asked)
        }

    @Test
    fun `loads the emoji once per account`() =
        runTest(dispatcher) {
            answerEmojis(alice.key, Outcome.Success(listOf(wiredCat)))
            val viewModel = viewModel()
            subscribe(viewModel)
            settings.current.value = AppSettings(themeId = "lain")
            runCurrent()
            assertEquals(lookups(alice.key), asked)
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
            assertEquals(lookups(alice.key), asked)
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
            assertEquals(lookups(alice.key), asked)
        }

    @Test
    fun `the state carries the remote emoji of the active account`() =
        runTest(dispatcher) {
            val remote =
                CustomEmoji(shortcode = "blobcat", url = "https://misskey.test/blobcat.png", domain = "misskey.test")
            val session =
                FakeAccountSession(account = alice.key, capabilities = Capabilities(setOf(Capability.RemoteEmojis)))
            session.emojis.remoteEmojis = {
                Outcome.Success(Page(items = listOf(remote), next = null, previous = null))
            }
            sessionsByAccount[alice.key] = session
            val viewModel = viewModel()
            subscribe(viewModel)
            assertEquals(listOf(remote), viewModel.state.value.remoteEmojis)
            accounts.activeAccount.value = null
            runCurrent()
            assertEquals(emptyList(), viewModel.state.value.remoteEmojis)
        }

    @Test
    fun `the state carries the active account's recent emoji`() =
        runTest(dispatcher) {
            val fire = RecentEmoji("🔥")
            val thumb = RecentEmoji("👍")
            recents.lists.value = mapOf(alice.key to listOf(fire), bob.key to listOf(thumb))
            val viewModel = viewModel()
            subscribe(viewModel)
            assertEquals(listOf(fire), viewModel.state.value.recentEmojis)
            accounts.activeAccount.value = bob
            runCurrent()
            assertEquals(listOf(thumb), viewModel.state.value.recentEmojis)
            accounts.activeAccount.value = null
            runCurrent()
            assertEquals(emptyList(), viewModel.state.value.recentEmojis)
        }

    @Test
    fun `useEmoji stores the pick for the active account`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            subscribe(viewModel)
            viewModel.useEmoji(EmojiChoice("blobcat", blobCat.url))
            runCurrent()
            val stored = RecentEmoji(emoji = "blobcat", url = blobCat.url)
            assertEquals(mapOf(alice.key to listOf(stored)), recents.lists.value)
            assertEquals(listOf(stored), viewModel.state.value.recentEmojis)
        }

    @Test
    fun `useEmoji without an active account does nothing`() =
        runTest(dispatcher) {
            accounts.activeAccount.value = null
            val viewModel = viewModel()
            subscribe(viewModel)
            viewModel.useEmoji(EmojiChoice("🔥", null))
            runCurrent()
            assertTrue(recents.lists.value.isEmpty())
        }
}
