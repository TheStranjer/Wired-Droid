package zone.thewired.droid.feature.profile

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ProfileHeaderLoadingTest {
    private val listens = List(5) { SampleData.scrobble("s$it") }

    private fun session(capabilities: Capabilities = Capabilities(setOf(Capability.Scrobbles))): FakeAccountSession {
        val session = FakeAccountSession(account = SampleData.accountKey(), capabilities = capabilities)
        session.profiles.profile = { Outcome.Success(ProfileFixtures.profile()) }
        session.scrobbles.scrobbles = { _, _ -> Outcome.Success(Page(listens, next = null, previous = null)) }
        return session
    }

    @Test
    fun `adds the latest listens where the server keeps them`() =
        runTest {
            val session = session()
            val state = session.loadHeader(accountId = "7", isSelf = true)
            assertEquals(listens.take(3), assertIs<ProfileHeaderState.Loaded>(state).listens)
            assertEquals<List<String>>(listOf("scrobbles 7 null"), session.scrobbles.calls)
        }

    @Test
    fun `shows no listens when they fail to load`() =
        runTest {
            val session = session()
            session.scrobbles.scrobbles = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            val state = session.loadHeader(accountId = "7", isSelf = true)
            assertEquals(emptyList(), assertIs<ProfileHeaderState.Loaded>(state).listens)
        }

    @Test
    fun `does not ask for listens where the server keeps none`() =
        runTest {
            val session = session(capabilities = Capabilities.NONE)
            val state = session.loadHeader(accountId = "7", isSelf = true)
            assertEquals(emptyList(), assertIs<ProfileHeaderState.Loaded>(state).listens)
            assertEquals<List<String>>(emptyList(), session.scrobbles.calls)
        }

    @Test
    fun `a failed profile is not given listens`() =
        runTest {
            val session = session()
            session.profiles.profile = { Outcome.Failure(SessionError.NotFound) }
            val state = session.loadHeader(accountId = "7", isSelf = true)
            assertEquals(ProfileHeaderState.Failed(SessionError.NotFound), state)
            assertEquals<List<String>>(emptyList(), session.scrobbles.calls)
        }

    @Test
    fun `a follow that ends frees the button and stores the relationship`() {
        val before =
            ProfileHeaderState.Loaded(
                profile = ProfileFixtures.profile(),
                relationship = ProfileFixtures.relationship(),
                isSelf = false,
                isFollowBusy = true,
            )
        val following = ProfileFixtures.relationship(isFollowing = true)
        val after = before.finishedFollow(updated = following)
        assertEquals(before.copy(relationship = following, isFollowBusy = false), after)
    }

    @Test
    fun `a follow that ends without an answer keeps the relationship`() {
        val before =
            ProfileHeaderState.Loaded(
                profile = ProfileFixtures.profile(),
                relationship = ProfileFixtures.relationship(),
                isSelf = false,
                isFollowBusy = true,
            )
        assertEquals(before.copy(isFollowBusy = false), before.finishedFollow(updated = null))
    }

    @Test
    fun `a follow that ends after the header was reloaded changes nothing`() {
        assertEquals(ProfileHeaderState.Loading, ProfileHeaderState.Loading.finishedFollow(updated = null))
    }
}
