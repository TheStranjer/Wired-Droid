package zone.thewired.droid

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.connected.ConnectedPreferencesRepository
import zone.thewired.droid.core.data.ranking.ModelSharing
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.session.ConnectedWeights
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.feature.settings.connected.ConnectedWeightsViewModel

/** The fakes of the Connected weights screen, for this module's tests. */
internal object ConnectedTestDoubles {
    /** A factory of a weights view model over [session], which answers `affinity` 1.5. */
    fun connectedWeightsViewModelFactory(
        session: FakeAccountSession,
        log: LogSink,
    ): ViewModelProvider.Factory {
        session.discovery.connectedWeights = { Outcome.Success(ConnectedWeights(affinity = 1.5)) }
        return viewModelFactory {
            initializer {
                ConnectedWeightsViewModel(
                    account = session.account.storageKey,
                    sessions = SessionProvider { session },
                    connected = ConnectedPreferencesRepository(sessions = { session }, log = log),
                    sharing = ModelSharing({ session }, TrainerTestDoubles.NoModels(), log),
                    log = log,
                )
            }
        }
    }
}
