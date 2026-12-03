package zone.thewired.droid.core.nowplaying

/** Picks the player whose play counts, by [priority]. */
public class SessionArbiter(
    /** How players rank. */
    private val priority: PlayerPriority,
) {
    /**
     * Which of [playing] counts. [chosen] is the player the reader picked, if any. When [isBypassed] (the reader
     * chooses every time), two or more players with no valid choice are [Arbitration.Contested].
     */
    public fun decide(
        playing: List<PlayingPlayer>,
        isBypassed: Boolean,
        chosen: String?,
    ): Arbitration {
        // Best first: by rank, then the earliest started (it keeps the scrobble), then by name.
        val bestFirst =
            compareBy<PlayingPlayer> { priority.rank(it.packageName) }
                .thenBy { it.startedAt }
                .thenBy { it.packageName }
        val ranked =
            playing
                .asSequence()
                .sortedWith(bestFirst)
                .map { it.packageName }
                .toList()
        return when {
            ranked.isEmpty() -> Arbitration.Idle
            chosen != null && chosen in ranked -> Arbitration.Winner(chosen)
            isBypassed && ranked.size > 1 -> Arbitration.Contested(ranked)
            else -> Arbitration.Winner(ranked.first())
        }
    }
}
