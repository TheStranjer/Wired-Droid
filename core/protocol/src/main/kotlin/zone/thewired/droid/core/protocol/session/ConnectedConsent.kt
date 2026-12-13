package zone.thewired.droid.core.protocol.session

/** How far a reader opts in to the Connected timeline. */
public enum class ConnectedConsent {
    /** Connected is hidden; the server ranks nothing for the reader. */
    Off,

    /** Ranked by the reader's weights and by likeness; nothing about their reading is kept. */
    Connected,

    /** Also learns from what the reader is served and reads; kept 30 days. */
    Learning,

    /** Ranked on the phone; the server keeps nothing about the reader's reading. */
    Device,
}
