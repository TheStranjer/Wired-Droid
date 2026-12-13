package zone.thewired.droid.core.protocol.admin

/** The settings of the limits tab: how long, large and many the things accounts make may be. */
public enum class LimitConfigField(
    override val kind: ConfigKind,
) : ConfigField {
    /** The longest a post may be. */
    PostLength(ConfigKind.Whole),

    /** The longest a post from another server may be. */
    RemotePostLength(ConfigKind.Whole),

    /** The longest the description of a media file may be. */
    DescriptionLength(ConfigKind.Whole),

    /** The most bytes an uploaded file may have. */
    UploadSize(ConfigKind.Whole),

    /** The most media files one post may carry. */
    MediaPerPost(ConfigKind.Whole),

    /** The most posts an account may pin. */
    PinnedPosts(ConfigKind.Whole),

    /** The longest a bio may be. */
    BioLength(ConfigKind.Whole),

    /** The longest a display name may be. */
    NameLength(ConfigKind.Whole),

    /** The most fields a profile may have. */
    ProfileFields(ConfigKind.Whole),

    /** The most fields a profile from another server may have. */
    RemoteProfileFields(ConfigKind.Whole),

    /** The longest the name of a profile field may be. */
    FieldNameLength(ConfigKind.Whole),

    /** The longest the value of a profile field may be. */
    FieldValueLength(ConfigKind.Whole),

    /** The most bytes an avatar may have. */
    AvatarSize(ConfigKind.Whole),

    /** The most bytes a banner may have. */
    BannerSize(ConfigKind.Whole),

    /** The longest the comment of a report may be. */
    ReportCommentLength(ConfigKind.Whole),

    /** The most accounts a profile may feature. */
    EndorsedAccounts(ConfigKind.Whole),
}
