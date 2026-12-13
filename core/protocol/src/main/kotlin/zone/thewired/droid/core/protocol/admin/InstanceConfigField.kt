package zone.thewired.droid.core.protocol.admin

/** The settings of the instance tab: what the server is called and who may read it signed out. */
public enum class InstanceConfigField(
    override val kind: ConfigKind,
) : ConfigField {
    /** The server's name. */
    Name(ConfigKind.Text),

    /** The account named as the server's contact. */
    ContactUsername(ConfigKind.Text),

    /** The address the server's admins are reached at. */
    Email(ConfigKind.Text),

    /** The long description of the server. */
    Description(ConfigKind.LongText),

    /** The one-line description of the server. */
    ShortDescription(ConfigKind.Text),

    /** The page saying whether the server is up. */
    StatusPage(ConfigKind.Text),

    /** The languages the server is run in. */
    Languages(ConfigKind.TextList),

    /** The address of the server's browser icon. */
    Favicon(ConfigKind.Text),

    /** The address of the picture other sites show for the server. */
    Thumbnail(ConfigKind.Text),

    /** The address of the picture behind the web interface. */
    Background(ConfigKind.Text),

    /** The preview formats the server offers to sites linking to it. */
    MetadataProviders(ConfigKind.Choices),

    /** Whether link previews of sensitive posts show their media. */
    UnfurlNsfw(ConfigKind.Flag),

    /** Whether the public timelines and the API are open. */
    Public(ConfigKind.Flag),

    /** Who may search only what the server itself holds. */
    LocalContentOnly(ConfigKind.Choice),

    /** Whether the local timeline is hidden from signed-out readers. */
    SignedOutLocalTimeline(ConfigKind.Choice),

    /** Whether the federated timeline is hidden from signed-out readers. */
    SignedOutFederatedTimeline(ConfigKind.Choice),

    /** Whether local profiles are hidden from signed-out readers. */
    SignedOutLocalProfiles(ConfigKind.Choice),

    /** Whether remote profiles are hidden from signed-out readers. */
    SignedOutRemoteProfiles(ConfigKind.Choice),

    /** Whether local posts are hidden from signed-out readers. */
    SignedOutLocalPosts(ConfigKind.Choice),

    /** Whether remote posts are hidden from signed-out readers. */
    SignedOutRemotePosts(ConfigKind.Choice),
}
