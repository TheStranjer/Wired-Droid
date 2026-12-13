package zone.thewired.droid.core.protocol.admin

/** The settings of the posts tab: post formats, how long remote posts are kept, and other servers' favicons. */
public enum class PostConfigField(
    override val kind: ConfigKind,
) : ConfigField {
    /** Whether the favicons of other servers are shown. */
    InstanceFavicons(ConfigKind.Flag),

    /** The formats a post may be written in. */
    PostFormats(ConfigKind.TextList),

    /** How many days posts from other servers are kept. */
    RemotePostRetention(ConfigKind.Whole),

    /** Whether the check of who may see each post of a thread is skipped. */
    SkipThreadContainment(ConfigKind.Flag),
}
