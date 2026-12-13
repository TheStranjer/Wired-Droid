package zone.thewired.droid.feature.admin.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.sessionFor
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.admin.AdminStat
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/** The identifier of the assisted account argument. */
private const val ACCOUNT = "account"

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "StatsViewModel"

/** How far back the period of the stats reaches. */
internal val STATS_PERIOD: Duration = 30.days

/** Holds the numbers of an account's server, over the last [STATS_PERIOD] where a number covers a period. */
@HiltViewModel(assistedFactory = StatsViewModel.Factory::class)
public class StatsViewModel
    @AssistedInject
    constructor(
        @Assisted(ACCOUNT) account: String,
        sessions: SessionProvider,
        /** What the time is, for where the period ends. */
        private val clock: Clock,
        /** Where the view model writes what it is doing, for failure reports. */
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for the stats of an account's server; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model of the stats of the server of the account whose key is [account]. */
            public fun create(
                @Assisted(ACCOUNT) account: String,
            ): StatsViewModel
        }

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { sessions.sessionFor(account) }

        /** The state as it changes. */
        private val mutableState = MutableStateFlow(StatsUiState())

        /** The numbers and what is going on with them. */
        public val state: StateFlow<StatsUiState> = mutableState.asStateFlow()

        init {
            reload()
        }

        /** Loads the numbers again, for the period ending now. */
        public fun reload() {
            val until = clock.now()
            val since = until - STATS_PERIOD
            debug("stats requested: $since to $until")
            mutableState.update { it.copy(isLoading = true) }
            viewModelScope.launch {
                when (val outcome = stats(since = since, until = until)) {
                    is Outcome.Success -> {
                        debug("stats arrived: ${outcome.value.size}")
                        mutableState.update { it.copy(stats = outcome.value, isLoading = false, error = null) }
                    }

                    is Outcome.Failure -> {
                        debug("stats failed: ${outcome.error}")
                        mutableState.update { it.copy(isLoading = false, error = outcome.error) }
                    }
                }
            }
        }

        /** The server's numbers from [since] to [until]; without a session the account counts as signed out. */
        private suspend fun stats(
            since: Instant,
            until: Instant,
        ): Outcome<List<AdminStat>> =
            sessionLookup.await()?.run { admin.stats.stats(since = since, until = until) }
                ?: Outcome.Failure(SessionError.Unauthorized)

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
