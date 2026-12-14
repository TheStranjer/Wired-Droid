package zone.thewired.droid.core.protocol.admin

/** Wired's Connected settings: how the server ranks and finds posts, and what it may use to. */
public enum class ConnectedConfigField(
    override val kind: ConfigKind,
) : ConfigField {
    /** `off`, `passive` or `crawl`. */
    Mode(ConfigKind.Choice),

    /** Whether post text is compared, with a text model the server has. */
    TextEmbeddings(ConfigKind.Flag),

    /** Whether images are compared, with an image model the server has. */
    ImageEmbeddings(ConfigKind.Flag),

    /** Whether the ranking is learned from what readers who opted in read. */
    LearnedRanking(ConfigKind.Flag),
}
