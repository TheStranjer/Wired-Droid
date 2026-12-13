package zone.thewired.droid.core.protocol.admin

/** The settings of the federation tab: whom the server federates with, how it fetches, and relays. */
public enum class FederationConfigField(
    override val kind: ConfigKind,
) : ConfigField {
    /** Whether the server federates at all. */
    Federating(ConfigKind.Flag),

    /** Whether accounts of other servers are refreshed. */
    ExternalUserSync(ConfigKind.Flag),

    /** The servers that get no private posts, each with a reason. */
    QuarantinedInstances(ConfigKind.PairList),

    /** The servers posts are never delivered to, each with a reason. */
    RejectedInstances(ConfigKind.PairList),

    /** Whether blocking an account unfollows it. */
    UnfollowBlocked(ConfigKind.Flag),

    /** Whether other servers are told about blocks. */
    OutgoingBlocks(ConfigKind.Flag),

    /** Whether posts of people who blocked the reader are shown. */
    BlockersVisible(ConfigKind.Flag),

    /** How many milliseconds a follow waits for the other server. */
    FollowHandshakeTimeout(ConfigKind.Whole),

    /** How many replies a post lists for other servers. */
    NoteRepliesLimit(ConfigKind.Whole),

    /** How deep an incoming reply thread is fetched. */
    IncomingRepliesDepth(ConfigKind.Whole),

    /** After how many days an unreachable server is given up on. */
    ReachabilityTimeout(ConfigKind.Whole),

    /** Whether relays may be used. */
    AllowRelay(ConfigKind.Flag),

    /** Whether fetches are signed. */
    SignedFetches(ConfigKind.Flag),

    /** Whether others must sign their fetches. */
    AuthorizedFetch(ConfigKind.Flag),

    /** Whether the client-to-server API is on. */
    ClientApi(ConfigKind.Flag),
}
