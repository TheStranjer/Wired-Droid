package zone.thewired.droid.feature.autoscrobble

/** The pick between competing players, as the pop-up shows it. */
public data class PlayerChoiceUiState(
    /** The players to pick from, best ranked first; empty when there is nothing to ask. */
    val options: List<PlayerOption> = emptyList(),
)
