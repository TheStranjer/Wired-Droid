package zone.thewired.droid

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import zone.thewired.droid.TestDoubles.account
import zone.thewired.droid.TestDoubles.storeOf
import zone.thewired.droid.TestDoubles.timelinePost
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.Profile
import zone.thewired.droid.core.model.Relationship
import zone.thewired.droid.core.protocol.session.EditableProfile
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.profile.EditProfileViewModel
import zone.thewired.droid.feature.profile.FollowListKind
import zone.thewired.droid.feature.profile.FollowListViewModel
import zone.thewired.droid.feature.profile.ImageReader
import zone.thewired.droid.feature.profile.ProfileViewModel

/** Shared fakes of the tests that open a profile, the profile editor or a follow list. */
internal object ProfileTestDoubles {
    /** The profile of the account [accountId]: a bio that says "About me", no header image, avatar or fields. */
    private fun profile(accountId: String): Profile =
        Profile(
            author =
                Author(
                    id = accountId,
                    handle = Handle("user$accountId", "example.social"),
                    displayName = "Profile $accountId",
                    avatarUrl = null,
                    emojis = emptyList(),
                    isBot = false,
                    isLocked = false,
                ),
            note = "<p>About me</p>",
            headerUrl = null,
            url = null,
            fields = emptyList(),
            followersCount = 3,
            followingCount = 2,
            postsCount = 1,
            createdAt = null,
        )

    /** A relationship with the account [id] in which nobody follows, requests, blocks or mutes anybody. */
    private fun strangers(id: String): Relationship =
        Relationship(
            accountId = id,
            isFollowing = false,
            isFollowedBy = false,
            isRequested = false,
            isBlocking = false,
            isMuting = false,
        )

    /**
     * A factory of a profile view model of the first test account looking at the account [accountId];
     * the profile has one post, "Hello profile". It also builds the profile editor's and the follow
     * list's view models.
     */
    fun profileViewModelFactory(accountId: String = "1"): ViewModelProvider.Factory {
        val owner = account("1").key
        val session = FakeAccountSession(account = owner)
        val post = timelinePost().copy(content = "<p>Hello profile</p>")
        session.profiles.profile = { id -> Outcome.Success(profile(id)) }
        session.profiles.relationship = { id -> Outcome.Success(strangers(id)) }
        session.profiles.posts = { _, _ -> Outcome.Success(Page(items = listOf(post), next = null, previous = null)) }
        val viewModel =
            ProfileViewModel(
                account = owner.storageKey,
                accountId = accountId,
                sessions = SessionProvider { session },
                store = storeOf(session),
                log = LogSink { _, _, _ -> },
            )
        session.profiles.editableProfile = { Outcome.Success(EditableProfile("Lain", "About me", emptyList())) }
        val editViewModel =
            EditProfileViewModel(
                account = owner.storageKey,
                sessions = SessionProvider { session },
                reader = ImageReader { null },
                log = LogSink { _, _, _ -> },
            )
        return viewModelFactory {
            initializer { viewModel }
            initializer { editViewModel }
            initializer { followListViewModel(session, accountId) }
        }
    }

    /**
     * A view model of the followers of [accountId], read through [session], whose one follower is the
     * account `2`, shown as "Friend".
     */
    private fun followListViewModel(
        session: FakeAccountSession,
        accountId: String,
    ): FollowListViewModel {
        val friend = SampleData.author("2").copy(displayName = "Friend", avatarUrl = null, emojis = emptyList())
        session.profiles.followers = { _, _ ->
            Outcome.Success(Page(items = listOf(friend), next = null, previous = null))
        }
        return FollowListViewModel(
            account = session.account.storageKey,
            accountId = accountId,
            kind = FollowListKind.Followers,
            sessions = SessionProvider { session },
            log = LogSink { _, _, _ -> },
        )
    }
}
