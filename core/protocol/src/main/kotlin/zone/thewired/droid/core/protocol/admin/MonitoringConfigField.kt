package zone.thewired.droid.core.protocol.admin

/** The settings of the monitoring tab: the new-users digest, the health check and the metrics endpoint. */
public enum class MonitoringConfigField(
    override val kind: ConfigKind,
) : ConfigField {
    /** Whether admins get an email about new users. */
    NewUsersDigest(ConfigKind.Flag),

    /** Whether the server answers health checks. */
    Healthcheck(ConfigKind.Flag),

    /** Whether the server publishes metrics. */
    Metrics(ConfigKind.Flag),

    /** Whether reading the metrics needs a password. */
    MetricsAuth(ConfigKind.Flag),

    /** The path the metrics are read at. */
    MetricsPath(ConfigKind.Text),

    /** The format the metrics come in. */
    MetricsFormat(ConfigKind.Choice),

    /** The addresses that may read the metrics. */
    MetricsIpWhitelist(ConfigKind.TextList),
}
