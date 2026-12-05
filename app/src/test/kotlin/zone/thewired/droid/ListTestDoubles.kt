package zone.thewired.droid

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.TimelineList
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.lists.ListMembersViewModel
import zone.thewired.droid.feature.lists.ListsViewModel

/** The fakes of the list screens, for this module's tests. */
internal object ListTestDoubles {
    /** The one member of the list: "Friend", with the id `2` and no pictures. */
    private val friend =
        SampleData.author("2").copy(displayName = "Friend", avatarUrl = null, emojis = emptyList())

    /** A factory of a lists view model over [session], which serves the list "friends". */
    fun listsViewModelFactory(
        session: FakeAccountSession,
        log: LogSink,
    ): ViewModelProvider.Factory {
        serveFriends(session)
        return viewModelFactory {
            initializer {
                ListsViewModel(
                    account = session.account.storageKey,
                    sessions = SessionProvider { session },
                    log = log,
                )
            }
        }
    }

    /** A factory of a members view model over [session] for the list [listId], which has one member. */
    fun listMembersViewModelFactory(
        session: FakeAccountSession,
        listId: String,
        log: LogSink,
    ): ViewModelProvider.Factory {
        serveFriends(session)
        return viewModelFactory {
            initializer {
                ListMembersViewModel(
                    account = session.account.storageKey,
                    listId = listId,
                    sessions = SessionProvider { session },
                    log = log,
                )
            }
        }
    }

    /** Makes [session] answer with the list "friends" and its one member. */
    private fun serveFriends(session: FakeAccountSession) {
        session.lists.lists = { Outcome.Success(listOf(TimelineList("7", "friends"))) }
        session.lists.members = { _, _ -> Outcome.Success(Page(listOf(friend), next = null, previous = null)) }
    }
}
