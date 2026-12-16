package zone.thewired.droid.shell

import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.TestDoubles.account
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import kotlin.test.Test
import kotlin.test.assertEquals

/** What [AccountEmojis] loads of other instances' emoji. */
class AccountEmojisTest {
    private val key = account("1").key
    private val session =
        FakeAccountSession(account = key, capabilities = Capabilities(setOf(Capability.RemoteEmojis)))

    @get:Rule
    val diagnostics = FailureDiagnostics()

    private fun emojis(session: AccountSession?) =
        AccountEmojis(sessions = SessionProvider { session }, log = diagnostics.log)

    private fun remote(shortcode: String) =
        CustomEmoji(shortcode = shortcode, url = "https://misskey.test/$shortcode.png", domain = "misskey.test")

    private fun page(
        emoji: CustomEmoji,
        next: Cursor?,
    ): Outcome<Page<CustomEmoji>> = Outcome.Success(Page(items = listOf(emoji), next = next, previous = null))

    @Test
    fun `a server without the capability loads nothing and asks nothing`() =
        runTest {
            val plain = FakeAccountSession(account = key)

            assertEquals(emptyList(), emojis(plain).loadRemote(key))
            assertEquals(emptyList<String>(), plain.emojis.calls)
        }

    @Test
    fun `follows pages until there is no next`() =
        runTest {
            val cursors = mutableListOf<Cursor?>()
            session.emojis.remoteEmojis = { cursor ->
                cursors += cursor
                if (cursor == null) page(remote("blobcat"), Cursor("2")) else page(remote("foxtan"), null)
            }

            assertEquals(listOf(remote("blobcat"), remote("foxtan")), emojis(session).loadRemote(key))
            assertEquals(listOf(null, Cursor("2")), cursors)
        }

    @Test
    fun `stops after ten pages`() =
        runTest {
            session.emojis.remoteEmojis = { page(remote("blobcat"), Cursor("more")) }

            assertEquals(10, emojis(session).loadRemote(key).size)
            assertEquals(List(10) { "remoteEmojis" }, session.emojis.calls)
        }

    @Test
    fun `a failure keeps what came before`() =
        runTest {
            session.emojis.remoteEmojis = { cursor ->
                if (cursor == null) page(remote("blobcat"), Cursor("2")) else Outcome.Failure(SessionError.NotFound)
            }

            assertEquals(listOf(remote("blobcat")), emojis(session).loadRemote(key))
        }

    @Test
    fun `no session loads nothing`() =
        runTest {
            assertEquals(emptyList(), emojis(session = null).loadRemote(key))
        }
}
