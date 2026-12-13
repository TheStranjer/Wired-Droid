package zone.thewired.droid.core.protocol.admin

/** The settings of the link previews tab: which links get a preview, and how it is fetched. */
public enum class LinkConfigField(
    override val kind: ConfigKind,
) : ConfigField {
    /** Whether link previews are fetched. */
    RichMedia(ConfigKind.Flag),

    /** The parsers that read a preview out of a page. */
    Parsers(ConfigKind.TextList),

    /** How many milliseconds fetching a preview may take. */
    Timeout(ConfigKind.Whole),

    /** The rules that decide how long a preview is kept. */
    TtlSetters(ConfigKind.TextList),

    /** The top-level domains whose links get no preview. */
    IgnoredTlds(ConfigKind.TextList),

    /** The hosts whose links get no preview. */
    IgnoredHosts(ConfigKind.TextList),
}
