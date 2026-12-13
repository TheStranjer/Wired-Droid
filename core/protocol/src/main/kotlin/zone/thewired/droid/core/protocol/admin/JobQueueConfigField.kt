package zone.thewired.droid.core.protocol.admin

/** The settings of the job queues tab: the connection pools the server reaches other servers and files with. */
public enum class JobQueueConfigField(
    override val kind: ConfigKind,
) : ConfigField {
    /** How long opening a connection may take, in milliseconds. */
    ConnectTimeout(ConfigKind.Whole),

    /** How many times getting a connection is tried. */
    AcquisitionRetries(ConfigKind.Whole),

    /** How long to wait between tries to get a connection, in milliseconds. */
    AcquisitionWait(ConfigKind.Whole),

    /** How many times a request is retried. */
    Retry(ConfigKind.Whole),

    /** How many connections may be open. */
    MaxConnections(ConfigKind.Whole),

    /** How long a connection may sit idle before it is closed, in milliseconds. */
    MaxIdleTime(ConfigKind.Whole),

    /** The share of connections reclaimed when all are taken. */
    ReclaimMultiplier(ConfigKind.Decimal),

    /** The workers of the default pool. */
    DefaultSize(ConfigKind.Whole),

    /** The requests that may wait for the default pool. */
    DefaultMaxWaiting(ConfigKind.Whole),

    /** How long the default pool waits for an answer, in milliseconds. */
    DefaultRecvTimeout(ConfigKind.Whole),

    /** The workers of the federation pool. */
    FederationSize(ConfigKind.Whole),

    /** The requests that may wait for the federation pool. */
    FederationMaxWaiting(ConfigKind.Whole),

    /** How long the federation pool waits for an answer, in milliseconds. */
    FederationRecvTimeout(ConfigKind.Whole),

    /** The workers of the link preview pool. */
    RichMediaSize(ConfigKind.Whole),

    /** The requests that may wait for the link preview pool. */
    RichMediaMaxWaiting(ConfigKind.Whole),

    /** How long the link preview pool waits for an answer, in milliseconds. */
    RichMediaRecvTimeout(ConfigKind.Whole),

    /** The workers of the media pool. */
    MediaSize(ConfigKind.Whole),

    /** The requests that may wait for the media pool. */
    MediaMaxWaiting(ConfigKind.Whole),

    /** How long the media pool waits for an answer, in milliseconds. */
    MediaRecvTimeout(ConfigKind.Whole),

    /** The connections of the federation hackney pool. */
    HackneyFederationConnections(ConfigKind.Whole),

    /** The timeout of the federation hackney pool, in milliseconds. */
    HackneyFederationTimeout(ConfigKind.Whole),

    /** The connections of the media hackney pool. */
    HackneyMediaConnections(ConfigKind.Whole),

    /** The timeout of the media hackney pool, in milliseconds. */
    HackneyMediaTimeout(ConfigKind.Whole),

    /** The connections of the link preview hackney pool. */
    HackneyRichMediaConnections(ConfigKind.Whole),

    /** The timeout of the link preview hackney pool, in milliseconds. */
    HackneyRichMediaTimeout(ConfigKind.Whole),

    /** The connections of the upload hackney pool. */
    HackneyUploadConnections(ConfigKind.Whole),

    /** The timeout of the upload hackney pool, in milliseconds. */
    HackneyUploadTimeout(ConfigKind.Whole),
}
