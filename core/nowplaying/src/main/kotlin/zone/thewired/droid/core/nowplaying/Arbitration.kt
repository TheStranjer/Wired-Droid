package zone.thewired.droid.core.nowplaying

/** Which player's play counts now. */
public sealed interface Arbitration {
    /** None is playing. */
    public data object Idle : Arbitration

    /** [player] counts; the others are treated as paused. */
    public data class Winner(
        /** The package name of the player that counts. */
        val player: String,
    ) : Arbitration

    /** Several play and the reader asked to choose: none counts until they do. */
    public data class Contested(
        /** The package names of the players, best ranked first. */
        val players: List<String>,
    ) : Arbitration
}
