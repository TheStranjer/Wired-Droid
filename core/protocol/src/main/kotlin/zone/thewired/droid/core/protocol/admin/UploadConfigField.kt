package zone.thewired.droid.core.protocol.admin

/** The settings of the uploads tab: where uploaded files go, and what they are named and described. */
public enum class UploadConfigField(
    override val kind: ConfigKind,
) : ConfigField {
    /** Where uploaded files are stored. */
    Uploader(ConfigKind.Choice),

    /** The folder local uploads are written to. */
    LocalFolder(ConfigKind.Text),

    /** The IPFS gateway files are read from. */
    IpfsGetGateway(ConfigKind.Text),

    /** The IPFS gateway files are written to. */
    IpfsPostGateway(ConfigKind.Text),

    /** The S3 bucket files are stored in. */
    S3Bucket(ConfigKind.Text),

    /** The namespace of the S3 bucket. */
    S3Namespace(ConfigKind.Text),

    /** Whether files are streamed to S3. */
    S3Streaming(ConfigKind.Flag),

    /** What replaces the S3 namespace in the addresses of files. */
    S3TruncatedNamespace(ConfigKind.Text),

    /** How many milliseconds an upload may take. */
    Timeout(ConfigKind.Whole),

    /** Whether posts link to their attachments. */
    AttachmentLinks(ConfigKind.Flag),

    /** Whether the media of a deleted post is deleted too. */
    CleanupAttachments(ConfigKind.Flag),

    /** Whether the address of a file ends with its name. */
    LinkName(ConfigKind.Flag),

    /** How many characters of a file's name are shown. */
    FilenameLength(ConfigKind.Whole),

    /** The description given to media uploaded without one. */
    DefaultDescription(ConfigKind.Text),

    /** The address uploaded files are served from. */
    BaseUrl(ConfigKind.Text),
}
