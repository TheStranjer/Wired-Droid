package zone.thewired.droid.feature.autoscrobble

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import javax.inject.Inject

/** The name this class writes its log lines under. */
private const val LOG_TAG = "PlayerChoice"

/** How long the state stays hot after the last collector leaves, so a rotation does not reload it. */
private const val STOP_TIMEOUT_MILLIS = 5_000L

/** Offers the competing players by name and passes the reader's pick on. */
@HiltViewModel
public class PlayerChoiceViewModel
    @Inject
    constructor(
        /** The players competing to count. */
        private val contest: PlayerContest,
        /** Names the players. */
        private val labels: PlayerLabels,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
    ) : ViewModel() {
        /** The contest the reader set aside with "not now", if any. */
        private val dismissed = MutableStateFlow<List<String>?>(null)

        /** The players to pick from; empty without a contest, or while the one set aside lasts. */
        public val state: StateFlow<PlayerChoiceUiState> =
            combine(contest.contested, dismissed) { players, setAside ->
                if (players.isEmpty() || players == setAside) {
                    PlayerChoiceUiState()
                } else {
                    PlayerChoiceUiState(players.map { optionFor(it) })
                }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(stopTimeoutMillis = STOP_TIMEOUT_MILLIS),
                initialValue = PlayerChoiceUiState(),
            )

        /** The reader picked [player]. */
        public fun choose(player: String) {
            contest.choose(player)
            debug("chose $player")
        }

        /** The reader set this contest aside; a different set of players asks again. */
        public fun notNow() {
            dismissed.value = contest.contested.value
            debug("not now")
        }

        /** [player] under its name, as the pop-up offers it. */
        private fun optionFor(player: String): PlayerOption =
            PlayerOption(packageName = player, label = labels.label(player))

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
