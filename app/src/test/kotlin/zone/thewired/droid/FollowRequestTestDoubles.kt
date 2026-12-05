package zone.thewired.droid

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import zone.thewired.droid.TestDoubles.account
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.notifications.FollowRequestsViewModel

/** Shared fakes of the tests that open the follow requests. */
internal object FollowRequestTestDoubles {
    /**
     * A factory of a follow requests view model of the first test account, for which "Lain" waits, an account
     * with the server id "1", whose profile the sample profile view model serves.
     */
    fun followRequestsViewModelFactory(): ViewModelProvider.Factory {
        val owner = account("1").key
        val session = FakeAccountSession(account = owner)
        val lain = SampleData.author("1").copy(displayName = "Lain", avatarUrl = null, emojis = emptyList())
        session.notifications.followRequests = {
            Outcome.Success(Page(items = listOf(lain), next = null, previous = null))
        }
        val viewModel =
            FollowRequestsViewModel(
                account = owner.storageKey,
                sessions = SessionProvider { session },
                log = LogSink { _, _, _ -> },
            )
        return viewModelFactory { initializer { viewModel } }
    }
}
