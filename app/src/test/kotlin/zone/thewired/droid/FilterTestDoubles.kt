package zone.thewired.droid

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.protocol.session.ContentFilter
import zone.thewired.droid.core.protocol.session.FilterKeyword
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.feature.settings.filters.FilterEditorViewModel
import zone.thewired.droid.feature.settings.filters.FiltersViewModel
import kotlin.time.Clock

/** The fakes of the content filter screens, for this module's tests. */
internal object FilterTestDoubles {
    /** The one filter the server has: "spoilers", with the id `12`. */
    private val spoilers =
        ContentFilter(
            id = "12",
            title = "spoilers",
            contexts = setOf(FilterContext.Home),
            action = FilterAction.Warn,
            keywords = listOf(FilterKeyword("31", "finale", true)),
            expiresAt = null,
        )

    /** A factory of a filter list view model over [session], which serves the filter "spoilers". */
    fun filtersViewModelFactory(
        session: FakeAccountSession,
        log: LogSink,
    ): ViewModelProvider.Factory {
        serveSpoilers(session)
        return viewModelFactory {
            initializer {
                FiltersViewModel(
                    account = session.account.storageKey,
                    sessions = SessionProvider { session },
                    log = log,
                )
            }
        }
    }

    /** A factory of an editor view model over [session] for the filter [filterId], or for a new one when null. */
    fun filterEditorViewModelFactory(
        session: FakeAccountSession,
        filterId: String?,
        log: LogSink,
    ): ViewModelProvider.Factory {
        serveSpoilers(session)
        return viewModelFactory {
            initializer {
                FilterEditorViewModel(
                    account = session.account.storageKey,
                    filterId = filterId,
                    sessions = SessionProvider { session },
                    clock = Clock.System,
                    log = log,
                )
            }
        }
    }

    /** Makes [session] answer with the filter "spoilers". */
    private fun serveSpoilers(session: FakeAccountSession) {
        session.filters.filters = { Outcome.Success(listOf(spoilers)) }
    }
}
