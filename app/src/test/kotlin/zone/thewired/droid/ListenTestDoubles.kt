package zone.thewired.droid

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.profile.ListenHistoryViewModel

/** Fakes for the tests that open the listen history. */
internal object ListenTestDoubles {
    /** A factory of a listen history view model of the first test account whose one listen is "Duvet". */
    fun listenHistoryViewModelFactory(): ViewModelProvider.Factory {
        val owner = TestDoubles.account("1").key
        val session = FakeAccountSession(account = owner, capabilities = Capabilities(setOf(Capability.Scrobbles)))
        session.scrobbles.scrobbles = { _, _ ->
            Outcome.Success(Page(items = listOf(SampleData.scrobble(title = "Duvet")), next = null, previous = null))
        }
        val viewModel =
            ListenHistoryViewModel(
                account = owner.storageKey,
                accountId = "1",
                sessions = SessionProvider { session },
                log = LogSink { _, _, _ -> },
                appSettings = TestDoubles.FakeSettingsRepository(),
            )
        return viewModelFactory { initializer { viewModel } }
    }
}
