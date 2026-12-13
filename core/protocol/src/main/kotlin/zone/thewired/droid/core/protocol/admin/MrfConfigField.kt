package zone.thewired.droid.core.protocol.admin

/** The settings of the MRF tab: the message rewrite policies and the lists they act on. */
public enum class MrfConfigField(
    override val kind: ConfigKind,
) : ConfigField {
    /** The policies that are active. */
    Policies(ConfigKind.Choices),

    /** Whether the policies are published. */
    Transparency(ConfigKind.Flag),

    /** The only servers accepted, each with a reason. */
    Accept(ConfigKind.PairList),

    /** The blocked servers. */
    Reject(ConfigKind.PairList),

    /** The servers whose deletions are ignored. */
    RejectDeletes(ConfigKind.PairList),

    /** The servers whose media is stripped. */
    MediaRemoval(ConfigKind.PairList),

    /** The servers whose media is marked sensitive. */
    MediaNsfw(ConfigKind.PairList),

    /** The servers whose avatars are stripped. */
    AvatarRemoval(ConfigKind.PairList),

    /** The servers whose banners are stripped. */
    BannerRemoval(ConfigKind.PairList),

    /** The servers whose profile backgrounds are stripped. */
    BackgroundRemoval(ConfigKind.PairList),

    /** The servers whose reports are ignored. */
    ReportRemoval(ConfigKind.PairList),

    /** The servers kept off the federated timeline. */
    FederatedTimelineRemoval(ConfigKind.PairList),

    /** The servers whose posts are made followers-only. */
    FollowersOnly(ConfigKind.PairList),

    /** The words that get a post rejected. */
    KeywordReject(ConfigKind.TextList),

    /** The words that get a post unlisted. */
    KeywordUnlisted(ConfigKind.TextList),

    /** The patterns replaced in posts, each with its replacement. */
    KeywordReplace(ConfigKind.PairList),

    /** The number of mentions above which a post is unlisted. */
    HellthreadDelist(ConfigKind.Whole),

    /** The number of mentions above which a post is rejected. */
    HellthreadReject(ConfigKind.Whole),

    /** After how many seconds a post counts as old. */
    AgeThreshold(ConfigKind.Whole),

    /** What happens to old posts. */
    AgeActions(ConfigKind.Choices),

    /** The hashtags that mark a post sensitive. */
    HashtagSensitive(ConfigKind.TextList),

    /** The hashtags that get a post rejected. */
    HashtagReject(ConfigKind.TextList),

    /** The hashtags that get a post unlisted. */
    HashtagUnlisted(ConfigKind.TextList),
}
