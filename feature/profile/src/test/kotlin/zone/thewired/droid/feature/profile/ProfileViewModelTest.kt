package zone.thewired.droid.feature.profile

import androidx.paging.LoadState
import androidx.paging.testing.ErrorRecovery
import androidx.paging.testing.LoadErrorHandler
import androidx.paging.testing.asSnapshot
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
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.paging.SessionErrorException
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Relationship
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.core.ui.richtext.RichLink
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val profile = ProfileFixtures.profile()
    private val first = SampleData.post("1")
    private val second = SampleData.post("2")

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.profiles.profile = { Outcome.Success(profile) }
        session.profiles.relationship = { Outcome.Success(ProfileFixtures.relationship(accountId = it)) }
        session.profiles.posts = { _, _ -> page(first, second) }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun page(vararg posts: Post): Outcome<Page<Post>> = Outcome.Success(Page(posts.toList(), null, null))

    private fun newViewModel(
        accountId: String = "7",
        sessions: SessionProvider = SessionProvider { session },
        account: String = key.storageKey,
        log: LogSink = diagnostics.log,
    ) = ProfileViewModel(account = account, accountId = accountId, sessions = sessions, log = log)

    /** Collects the view model's events as a screen would; the list grows as events arrive. */
    private fun TestScope.collectEvents(viewModel: ProfileViewModel): List<ProfileEvent> {
        val events = mutableListOf<ProfileEvent>()
        backgroundScope.launch { viewModel.events.collect { events += it } }
        runCurrent()
        return events
    }

    private fun loaded(
        relationship: Relationship? = ProfileFixtures.relationship(),
        isSelf: Boolean = false,
        isFollowBusy: Boolean = false,
    ) = ProfileHeaderState.Loaded(
        profile = profile,
        relationship = relationship,
        isSelf = isSelf,
        isFollowBusy = isFollowBusy,
    )

    @Test
    fun `loads the profile and the relationship of someone else`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            assertEquals(ProfileHeaderState.Loading, viewModel.header.value)
            runCurrent()
            assertEquals(loaded(), viewModel.header.value)
            assertEquals(listOf("profile 7", "relationship 7"), session.profiles.calls)
        }

    @Test
    fun `loads only the profile when it is the account's own`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(accountId = key.userId)
            runCurrent()
            assertEquals(loaded(relationship = null, isSelf = true), viewModel.header.value)
            assertEquals(listOf("profile ${key.userId}"), session.profiles.calls)
        }

    @Test
    fun `fails the header when the profile cannot be loaded`() =
        runTest(dispatcher) {
            session.profiles.profile = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            runCurrent()
            assertEquals(ProfileHeaderState.Failed(SessionError.NotFound), viewModel.header.value)
            assertEquals(listOf("profile 7"), session.profiles.calls)
        }

    @Test
    fun `fails the header when the relationship cannot be loaded`() =
        runTest(dispatcher) {
            session.profiles.relationship = { Outcome.Failure(SessionError.Server(status = 500, message = "")) }
            val viewModel = newViewModel()
            runCurrent()
            val error = SessionError.Server(status = 500, message = "")
            assertEquals(ProfileHeaderState.Failed(error), viewModel.header.value)
        }

    @Test
    fun `fails the header as unauthorized when the account has no session`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            runCurrent()
            assertEquals(ProfileHeaderState.Failed(SessionError.Unauthorized), viewModel.header.value)
            assertEquals(emptyList(), session.profiles.calls)
        }

    @Test
    fun `fails the header as unauthorized when the account key is malformed`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(account = "garbage")
            runCurrent()
            assertEquals(ProfileHeaderState.Failed(SessionError.Unauthorized), viewModel.header.value)
        }

    @Test
    fun `loads the header again on retry`() =
        runTest(dispatcher) {
            session.profiles.profile = { Outcome.Failure(SessionError.Network(detail = "offline")) }
            val viewModel = newViewModel()
            runCurrent()
            assertIs<ProfileHeaderState.Failed>(viewModel.header.value)
            session.profiles.profile = { Outcome.Success(profile) }
            viewModel.reload()
            assertEquals(ProfileHeaderState.Loading, viewModel.header.value)
            runCurrent()
            assertEquals(loaded(), viewModel.header.value)
            assertEquals(listOf("profile 7", "profile 7", "relationship 7"), session.profiles.calls)
        }

    @Test
    fun `follows an account that is not followed`() =
        runTest(dispatcher) {
            val following = ProfileFixtures.relationship(isFollowing = true)
            session.profiles.setFollowing = { _, _ -> Outcome.Success(following) }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.toggleFollow()
            assertEquals(loaded(isFollowBusy = true), viewModel.header.value)
            runCurrent()
            assertEquals(loaded(relationship = following), viewModel.header.value)
            assertEquals("setFollowing 7 true", session.profiles.calls.last())
        }

    @Test
    fun `unfollows an account that is followed`() =
        runTest(dispatcher) {
            session.profiles.relationship = { Outcome.Success(ProfileFixtures.relationship(isFollowing = true)) }
            session.profiles.setFollowing = { _, _ -> Outcome.Success(ProfileFixtures.relationship()) }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.toggleFollow()
            runCurrent()
            assertEquals(loaded(), viewModel.header.value)
            assertEquals("setFollowing 7 false", session.profiles.calls.last())
        }

    @Test
    fun `takes back a follow request that is pending`() =
        runTest(dispatcher) {
            session.profiles.relationship = { Outcome.Success(ProfileFixtures.relationship(isRequested = true)) }
            session.profiles.setFollowing = { _, _ -> Outcome.Success(ProfileFixtures.relationship()) }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.toggleFollow()
            runCurrent()
            assertEquals(loaded(), viewModel.header.value)
            assertEquals("setFollowing 7 false", session.profiles.calls.last())
        }

    @Test
    fun `keeps the old relationship and reports a failed follow`() =
        runTest(dispatcher) {
            session.profiles.setFollowing = { _, _ -> Outcome.Failure(SessionError.RateLimited(5L)) }
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            runCurrent()
            viewModel.toggleFollow()
            runCurrent()
            assertEquals(loaded(), viewModel.header.value)
            assertEquals(listOf<ProfileEvent>(ProfileEvent.ShowError(SessionError.RateLimited(5L))), events)
        }

    @Test
    fun `ignores a second follow while the first one waits`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            viewModel.toggleFollow()
            viewModel.toggleFollow()
            runCurrent()
            assertEquals(1, session.profiles.calls.count { it.startsWith("setFollowing") })
        }

    @Test
    fun `ignores a follow without a loaded relationship`() =
        runTest(dispatcher) {
            val own = newViewModel(accountId = key.userId)
            val loading = newViewModel()
            loading.toggleFollow()
            runCurrent()
            own.toggleFollow()
            runCurrent()
            assertFalse(session.profiles.calls.any { it.startsWith("setFollowing") })
        }

    @Test
    fun `loads the first page of the posts of the account`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            assertEquals(listOf(first, second), viewModel.posts.asSnapshot())
            assertTrue("posts 7 null" in session.profiles.calls)
        }

    /** The error the first load of [viewModel]'s posts ended with. */
    private suspend fun loadError(viewModel: ProfileViewModel): Throwable? {
        var failure: Throwable? = null
        val handler =
            LoadErrorHandler { combinedLoadStates ->
                failure = (combinedLoadStates.refresh as? LoadState.Error)?.error
                ErrorRecovery.RETURN_CURRENT_SNAPSHOT
            }
        viewModel.posts.asSnapshot(handler)
        return failure
    }

    @Test
    fun `fails the posts as unauthorized when the account has no session`() =
        runTest(dispatcher) {
            val failure = loadError(newViewModel(sessions = SessionProvider { null }))
            assertEquals(SessionError.Unauthorized, assertIs<SessionErrorException>(failure).error)
        }

    @Test
    fun `fails the posts with the error of the server`() =
        runTest(dispatcher) {
            session.profiles.posts = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            val failure = loadError(newViewModel())
            assertEquals(SessionError.NotFound, assertIs<SessionErrorException>(failure).error)
        }

    @Test
    fun `leaves breadcrumbs for a page and a failure`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val sink = LogSink { _, _, message -> lines += message }
            newViewModel(log = sink).posts.asSnapshot()
            session.profiles.posts = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            assertIs<SessionErrorException>(loadError(newViewModel(log = sink)))
            assertTrue("page requested (first)" in lines)
            assertTrue("page arrived: 2 items, next cursor absent" in lines)
            assertTrue(lines.any { it.startsWith("page failed:") })
        }

    @Test
    fun `leaves breadcrumbs for the profile, a follow, a vote and a missing session`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val sink = LogSink { _, _, message -> lines += message }
            session.profiles.setFollowing = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            session.publishing.vote = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel(log = sink)
            runCurrent()
            viewModel.toggleFollow()
            viewModel.onPostAction(first, PostAction.Vote(choices = listOf(0)))
            runCurrent()
            session.profiles.profile = { Outcome.Failure(SessionError.NotFound) }
            viewModel.reload()
            runCurrent()
            assertIs<SessionErrorException>(loadError(newViewModel(sessions = SessionProvider { null }, log = sink)))
            assertTrue("profile requested" in lines)
            assertTrue("profile arrived" in lines)
            assertTrue(lines.any { it.startsWith("profile failed:") })
            assertTrue("follow change requested" in lines)
            assertTrue(lines.any { it.startsWith("follow change failed:") })
            assertTrue(lines.any { it.startsWith("vote failed:") })
            assertTrue("no session for the account" in lines)
        }

    @Test
    fun `shows a favourite at once through the overrides`() =
        runTest(dispatcher) {
            session.interactions.setFavourite = { _, favourite ->
                Outcome.Success(first.copy(isFavourited = favourite, favouritesCount = 9))
            }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.onPostAction(first, PostAction.ToggleFavourite)
            runCurrent()
            val shown = viewModel.posts.asSnapshot()
            assertEquals(listOf(true, false), shown.map { it.isFavourited })
            assertEquals(9, shown.first().favouritesCount)
            assertEquals(listOf("setFavourite 1 true"), session.interactions.calls)
        }

    @Test
    fun `boosts and bookmarks through the interactions`() =
        runTest(dispatcher) {
            session.interactions.setBoost = { _, boost -> Outcome.Success(first.copy(isBoosted = boost)) }
            session.interactions.setBookmark = { _, bookmark -> Outcome.Success(first.copy(isBookmarked = bookmark)) }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.onPostAction(first, PostAction.ToggleBoost)
            viewModel.onPostAction(second, PostAction.ToggleBookmark)
            runCurrent()
            assertEquals(listOf("setBoost 1 true", "setBookmark 2 true"), session.interactions.calls)
        }

    @Test
    fun `reacts to a post through the interactions`() =
        runTest(dispatcher) {
            session.interactions.setReaction = { _, _, _ -> Outcome.Success(first) }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.onPostAction(first, PostAction.ToggleReaction("👍", null))
            runCurrent()
            assertEquals(listOf("setReaction 1 👍 true"), session.interactions.calls)
        }

    @Test
    fun `reports a failed toggle`() =
        runTest(dispatcher) {
            session.interactions.setFavourite = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.onPostAction(first, PostAction.ToggleFavourite)
            runCurrent()
            assertEquals(listOf<ProfileEvent>(ProfileEvent.ShowError(SessionError.NotFound)), events)
        }

    @Test
    fun `reports a toggle without a session as unauthorized`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            val events = collectEvents(viewModel)
            viewModel.onPostAction(first, PostAction.ToggleBoost)
            runCurrent()
            assertEquals(listOf<ProfileEvent>(ProfileEvent.ShowError(SessionError.Unauthorized)), events)
        }

    @Test
    fun `replaces the poll after a vote`() =
        runTest(dispatcher) {
            val voted = checkNotNull(first.poll).copy(hasVoted = true, ownVotes = listOf(1), votesCount = 4)
            session.publishing.vote = { _, _ -> Outcome.Success(voted) }
            val viewModel = newViewModel()
            viewModel.onPostAction(first, PostAction.Vote(choices = listOf(1)))
            runCurrent()
            assertEquals(listOf(voted, second.poll), viewModel.posts.asSnapshot().map { it.poll })
            assertEquals(listOf("vote poll-1 [1]"), session.publishing.calls)
        }

    @Test
    fun `reports a failed vote`() =
        runTest(dispatcher) {
            session.publishing.vote = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.onPostAction(first, PostAction.Vote(choices = listOf(0)))
            runCurrent()
            assertEquals(listOf<ProfileEvent>(ProfileEvent.ShowError(SessionError.NotFound)), events)
        }

    @Test
    fun `reports a vote without a session as unauthorized`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            val events = collectEvents(viewModel)
            viewModel.onPostAction(first, PostAction.Vote(choices = listOf(0)))
            runCurrent()
            assertEquals(listOf<ProfileEvent>(ProfileEvent.ShowError(SessionError.Unauthorized)), events)
        }

    @Test
    fun `ignores a vote on a post without a poll`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.onPostAction(first.copy(poll = null), PostAction.Vote(choices = listOf(0)))
            runCurrent()
            assertEquals(emptyList(), events)
            assertEquals(emptyList(), session.publishing.calls)
        }

    @Test
    fun `turns navigation actions into events`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.onPostAction(first, PostAction.OpenThread)
            viewModel.onPostAction(first, PostAction.OpenAuthor(first.author))
            viewModel.onPostAction(second, PostAction.Reply)
            viewModel.onPostAction(second, PostAction.Quote)
            viewModel.onPostAction(second, PostAction.OpenMedia(index = 1))
            runCurrent()
            assertEquals(
                listOf(
                    ProfileEvent.OpenThread("1"),
                    ProfileEvent.OpenProfile(first.author.id),
                    ProfileEvent.Reply("2"),
                    ProfileEvent.Quote("2"),
                    ProfileEvent.OpenMedia("2", 1),
                ),
                events,
            )
        }

    @Test
    fun `turns a request for who engaged into an event`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.onPostAction(second, PostAction.OpenEngagement(EngagementKind.Boosts))
            runCurrent()
            assertEquals(listOf<ProfileEvent>(ProfileEvent.OpenEngagement("2", EngagementKind.Boosts)), events)
        }

    @Test
    fun `turns links of posts and of the bio into events`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            val tag = RichLink.Hashtag(name = "wired", url = "https://x/tags/wired")
            viewModel.onPostAction(first, PostAction.OpenLink(tag))
            viewModel.onLinkClick(RichLink.Url(url = "https://example.com/a"))
            viewModel.onLinkClick(RichLink.Mention(url = "https://x/@lain", text = "@lain"))
            runCurrent()
            assertEquals(
                listOf(
                    ProfileEvent.OpenHashtag("wired"),
                    ProfileEvent.OpenUrl("https://example.com/a"),
                    ProfileEvent.OpenUrl("https://x/@lain"),
                ),
                events,
            )
        }
}
