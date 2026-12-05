package zone.thewired.droid

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import zone.thewired.droid.TestDoubles.FakeAccountRepository
import zone.thewired.droid.TestDoubles.account
import zone.thewired.droid.core.datastore.AutoScrobbleOptIn
import zone.thewired.droid.core.datastore.AutoScrobbleRepository
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.feature.autoscrobble.AutoScrobbleOfferViewModel
import zone.thewired.droid.feature.autoscrobble.AutoScrobbleSettingsViewModel
import zone.thewired.droid.feature.autoscrobble.KeepListening
import zone.thewired.droid.feature.autoscrobble.ListenerRecovery
import zone.thewired.droid.feature.autoscrobble.ListenerStatus
import zone.thewired.droid.feature.autoscrobble.PlayerLabels
import zone.thewired.droid.feature.autoscrobble.StayRunningChecks
import zone.thewired.droid.core.datastore.AutoScrobbleSettings as StoredAutoScrobbleSettings

/** Fakes for the tests that open the auto-scrobble settings or the scrobble form's offer. */
internal object AutoScrobbleTestDoubles {
    /** A factory of an auto-scrobble settings view model over in-memory stores, without notification access. */
    fun autoScrobbleSettingsViewModelFactory(): ViewModelProvider.Factory {
        val viewModel =
            AutoScrobbleSettingsViewModel(
                repository = FakeAutoScrobbleRepository(),
                accounts = FakeAccountRepository(),
                recovery = FakeListenerRecovery(ListenerStatus.NotGranted),
                log = LogSink { _, _, _ -> },
                labels = PlayerLabels { it },
                checks = FakeStayRunningChecks(),
                keeper = KeepListening {},
            )
        return viewModelFactory { initializer { viewModel } }
    }

    /**
     * A factory of an auto-scrobble offer view model for one account, over in-memory stores. The reader's choice
     * starts at [optIn]: on unless a test wants the offer over the scrobble form.
     */
    fun autoScrobbleOfferViewModelFactory(optIn: AutoScrobbleOptIn = AutoScrobbleOptIn.On): ViewModelProvider.Factory {
        val viewModel =
            AutoScrobbleOfferViewModel(
                repository = FakeAutoScrobbleRepository(StoredAutoScrobbleSettings(optIn = optIn)),
                accounts = FakeAccountRepository(listOf(account("1"))),
                log = LogSink { _, _, _ -> },
            )
        return viewModelFactory { initializer { viewModel } }
    }

    /** A listener recovery that always finds [found] and counts the delayed checks asked of it. */
    class FakeListenerRecovery(
        /** What every check finds. */
        private val found: ListenerStatus = ListenerStatus.Running,
    ) : ListenerRecovery {
        override val status = MutableStateFlow<ListenerStatus?>(null)

        /** How many times [recheckSoon] was called. */
        var soonRechecks = 0

        override fun recheck(): ListenerStatus = found

        override fun recheckSoon() {
            soonRechecks++
        }
    }

    /** Checks of a phone that optimizes the app's battery use and has no autostart page. */
    private class FakeStayRunningChecks : StayRunningChecks {
        override fun isBatteryExempt(): Boolean = false

        override fun hasAutostartPage(): Boolean = false
    }

    /** An auto-scrobble repository held in memory, holding [initial] at first. */
    private class FakeAutoScrobbleRepository(
        initial: StoredAutoScrobbleSettings = StoredAutoScrobbleSettings(),
    ) : AutoScrobbleRepository {
        override val settings = MutableStateFlow(initial)

        override suspend fun update(transform: (StoredAutoScrobbleSettings) -> StoredAutoScrobbleSettings) {
            settings.value = transform(settings.value)
        }
    }
}
