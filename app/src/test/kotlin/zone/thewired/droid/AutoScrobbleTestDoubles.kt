package zone.thewired.droid

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import zone.thewired.droid.TestDoubles.FakeAccountRepository
import zone.thewired.droid.core.datastore.AutoScrobbleRepository
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.feature.autoscrobble.AutoScrobbleSettingsViewModel
import zone.thewired.droid.feature.autoscrobble.ListenerAccess
import zone.thewired.droid.feature.autoscrobble.PlayerLabels
import zone.thewired.droid.core.datastore.AutoScrobbleSettings as StoredAutoScrobbleSettings

/** Fakes for the tests that open the auto-scrobble settings. */
internal object AutoScrobbleTestDoubles {
    /** A factory of an auto-scrobble settings view model over in-memory stores, without notification access. */
    fun autoScrobbleSettingsViewModelFactory(): ViewModelProvider.Factory {
        val viewModel =
            AutoScrobbleSettingsViewModel(
                repository = FakeAutoScrobbleRepository(),
                accounts = FakeAccountRepository(),
                access = ListenerAccess { false },
                log = LogSink { _, _, _ -> },
                labels = PlayerLabels { it },
            )
        return viewModelFactory { initializer { viewModel } }
    }

    /** An auto-scrobble repository held in memory. */
    private class FakeAutoScrobbleRepository : AutoScrobbleRepository {
        override val settings = MutableStateFlow(StoredAutoScrobbleSettings())

        override suspend fun update(transform: (StoredAutoScrobbleSettings) -> StoredAutoScrobbleSettings) {
            settings.value = transform(settings.value)
        }
    }
}
