package zone.thewired.droid.navigation

import android.app.Application
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.TestDoubles.account
import zone.thewired.droid.TestDoubles.shellState
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.emoji.RecentEmoji
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.admin.StaffPermission
import zone.thewired.droid.core.protocol.admin.StaffRole
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.ui.account.EmojiShelf
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import zone.thewired.droid.core.ui.account.LocalActiveAccountId
import zone.thewired.droid.core.ui.account.LocalCustomEmojis
import zone.thewired.droid.core.ui.emoji.EmojiChoice
import zone.thewired.droid.shell.ShellUiState
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AccountLocalsProviderTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val wiredCat = CustomEmoji(shortcode = "wiredcat", url = "https://example.social/wiredcat.png")

    /** Shows what a post card would read from the locals under [state]. */
    private fun probe(state: ShellUiState) {
        compose.setContent {
            AccountLocalsProvider(state = state, onEmojiUse = {}) {
                val hasQuotes = LocalAccountCapabilities.current.has(Capability.QuotePosting)
                val shortcodes = LocalCustomEmojis.current.custom.joinToString { it.shortcode }
                Text("quotes=$hasQuotes emoji=[$shortcodes]")
            }
        }
    }

    /** Shows whose posts a card would take for its own under [state]. */
    private fun probeId(state: ShellUiState) {
        compose.setContent {
            AccountLocalsProvider(state = state, onEmojiUse = {}) {
                Text("id=${LocalActiveAccountId.current ?: "none"}")
            }
        }
    }

    /** Shows which admin capabilities a screen would see under [state]. */
    private fun probeAdmin(state: ShellUiState) {
        compose.setContent {
            AccountLocalsProvider(state = state, onEmojiUse = {}) {
                val hasReports = LocalAccountCapabilities.current.has(Capability.AdminReports)
                val hasConfig = LocalAccountCapabilities.current.has(Capability.AdminConfig)
                Text("reports=$hasReports config=$hasConfig")
            }
        }
    }

    /** A state whose active account is on a server with the report and config admin capabilities. */
    private fun adminState(): ShellUiState {
        val features = setOf(Capability.AdminReports, Capability.AdminConfig)
        return shellState(listOf(account("1").copy(capabilities = Capabilities(features))))
    }

    @Test
    fun `hides the admin capabilities the staff role lacks`() {
        probeAdmin(adminState().copy(staffRole = StaffRole(setOf(StaffPermission.ManageReports))))
        compose.onNodeWithText("reports=true config=false").assertIsDisplayed()
    }

    @Test
    fun `an ordinary account has no admin capability`() {
        probeAdmin(adminState())
        compose.onNodeWithText("reports=false config=false").assertIsDisplayed()
    }

    @Test
    fun `provides the active account's id`() {
        probeId(shellState(listOf(account("7"))))
        compose.onNodeWithText("id=7").assertIsDisplayed()
    }

    @Test
    fun `provides no id without an active account`() {
        probeId(shellState(accounts = emptyList()))
        compose.onNodeWithText("id=none").assertIsDisplayed()
    }

    @Test
    fun `hands the active account's capabilities and emoji to the content`() {
        val active = account("1").copy(capabilities = Capabilities(setOf(Capability.QuotePosting)))
        probe(shellState(listOf(active)).copy(customEmojis = listOf(wiredCat)))
        compose.onNodeWithText("quotes=true emoji=[wiredcat]").assertIsDisplayed()
    }

    @Test
    fun `provides the recent emoji and remembers a pick`() {
        val used = mutableListOf<EmojiChoice>()
        var shelf: EmojiShelf? = null
        val state = shellState(listOf(account("1"))).copy(recentEmojis = listOf(RecentEmoji("🔥")))
        compose.setContent {
            AccountLocalsProvider(state = state, onEmojiUse = { used += it }) {
                shelf = LocalCustomEmojis.current
                Text("probe")
            }
        }
        compose.onNodeWithText("probe").assertIsDisplayed()
        val provided = checkNotNull(shelf)
        assertEquals(listOf(EmojiChoice("🔥", null)), provided.recent)
        provided.onUsed(EmojiChoice("👍", null))
        assertEquals(listOf(EmojiChoice("👍", null)), used)
    }

    @Test
    fun `provides the remote emoji`() {
        var shelf: EmojiShelf? = null
        val remote = wiredCat.copy(domain = "misskey.test")
        val state = shellState(listOf(account("1"))).copy(remoteEmojis = listOf(remote))
        compose.setContent {
            AccountLocalsProvider(state = state, onEmojiUse = {}) {
                shelf = LocalCustomEmojis.current
                Text("probe")
            }
        }
        compose.onNodeWithText("probe").assertIsDisplayed()
        assertEquals(state.remoteEmojis, checkNotNull(shelf).remote)
    }

    @Test
    fun `hands over no capabilities and no emoji without an active account`() {
        probe(shellState(accounts = emptyList()))
        compose.onNodeWithText("quotes=false emoji=[]").assertIsDisplayed()
    }
}
