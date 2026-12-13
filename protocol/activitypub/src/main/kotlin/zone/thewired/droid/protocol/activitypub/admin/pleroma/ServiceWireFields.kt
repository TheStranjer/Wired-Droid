package zone.thewired.droid.protocol.activitypub.admin.pleroma

import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.protocol.admin.MailerConfigField
import zone.thewired.droid.core.protocol.admin.MonitoringConfigField
import zone.thewired.droid.core.protocol.admin.OtherConfigField

/** The config group of the metrics endpoint, which is not the dialect's main one. */
private const val METRICS_GROUP = ":prometheus"

/** The subkey of a switch. */
private const val ENABLED = "enabled"

/** The email services, by option name. */
private val ADAPTER_OPTIONS: Map<String, ConfigValue> =
    mapOf(
        "smtp" to adapter(name = "SMTP"),
        "sendmail" to adapter(name = "Sendmail"),
        "sendgrid" to adapter(name = "Sendgrid"),
        "mandrill" to adapter(name = "Mandrill"),
        "mailgun" to adapter(name = "Mailgun"),
        "mailjet" to adapter(name = "Mailjet"),
        "postmark" to adapter(name = "Postmark"),
        "sparkpost" to adapter(name = "SparkPost"),
        "amazon_ses" to adapter(name = "AmazonSES"),
        "dyn" to adapter(name = "Dyn"),
        "socketlabs" to adapter(name = "SocketLabs"),
        "gmail" to adapter(name = "Gmail"),
        "local" to adapter(name = "Local"),
    )

/** When SMTP does something, by option name. */
private val SMTP_WHEN_OPTIONS: Map<String, ConfigValue> =
    mapOf(
        "always" to atom(name = ":always"),
        "never" to atom(name = ":never"),
        "if_available" to atom(name = ":if_available"),
    )

/** The formats of the metrics, by option name. */
private val METRICS_FORMAT_OPTIONS: Map<String, ConfigValue> =
    mapOf(
        "text" to atom(name = ":text"),
        "protobuf" to atom(name = ":protobuf"),
    )

/** What admins and moderators can be allowed to do, by option name. */
private val PRIVILEGE_OPTIONS: Map<String, ConfigValue> =
    listOf(
        "users_read",
        "users_manage_invites",
        "users_manage_activation_state",
        "users_manage_tags",
        "users_manage_credentials",
        "users_delete",
        "messages_read",
        "messages_delete",
        "instances_delete",
        "reports_manage_reports",
        "moderation_log_read",
        "announcements_manage_announcements",
        "emoji_manage_emoji",
        "statistics_read",
    ).associateWith { ConfigValue.Text(text = ":$it") }

/** Where the mailer tab's settings live. */
private val MAILER_TAB_FIELDS: Map<ConfigField, WireField> =
    mapOf(
        MailerConfigField.Logo to dialect(key = "Pleroma.Emails.UserEmail", path = listOf("logo")),
        MailerConfigField.Enabled to mailer(name = ENABLED),
        MailerConfigField.Adapter to mailer(name = "adapter", options = ADAPTER_OPTIONS),
        MailerConfigField.ApiKey to mailer(name = "api_key"),
        MailerConfigField.AccessKey to mailer(name = "access_key"),
        MailerConfigField.AccessToken to mailer(name = "access_token"),
        MailerConfigField.Username to mailer(name = "username"),
        MailerConfigField.Password to mailer(name = "password"),
        MailerConfigField.Secret to mailer(name = "secret"),
        MailerConfigField.Auth to mailer(name = "auth", options = SMTP_WHEN_OPTIONS),
        MailerConfigField.Relay to mailer(name = "relay"),
        MailerConfigField.Ssl to mailer(name = "ssl"),
        MailerConfigField.Tls to mailer(name = "tls", options = SMTP_WHEN_OPTIONS),
        MailerConfigField.Port to mailer(name = "port"),
        MailerConfigField.ServerId to mailer(name = "server_id"),
        MailerConfigField.Region to mailer(name = "region"),
        MailerConfigField.Domain to mailer(name = "domain"),
        MailerConfigField.CmdPath to mailer(name = "cmd_path"),
        MailerConfigField.CmdArgs to mailer(name = "cmd_args"),
        MailerConfigField.Qmail to mailer(name = "qmail"),
        MailerConfigField.Retries to mailer(name = "retries"),
    )

/** Where the monitoring tab's settings live. */
private val MONITORING_TAB_FIELDS: Map<ConfigField, WireField> =
    mapOf(
        MonitoringConfigField.NewUsersDigest to
            dialect(key = "Pleroma.Emails.NewUsersDigestEmail", path = listOf(ENABLED)),
        MonitoringConfigField.Healthcheck to instance(name = "healthcheck"),
        MonitoringConfigField.Metrics to metrics(name = ENABLED),
        MonitoringConfigField.MetricsAuth to metrics(name = "auth"),
        MonitoringConfigField.MetricsPath to metrics(name = "path"),
        MonitoringConfigField.MetricsFormat to metrics(name = "format", options = METRICS_FORMAT_OPTIONS),
        MonitoringConfigField.MetricsIpWhitelist to metrics(name = "ip_whitelist"),
    )

/** Where the other tab's settings live. */
private val OTHER_TAB_FIELDS: Map<ConfigField, WireField> =
    mapOf(
        OtherConfigField.StaticDir to instance(name = "static_dir"),
        OtherConfigField.ProfileDirectory to instance(name = "profile_directory"),
        OtherConfigField.ReportStripStatus to instance(name = "report_strip_status"),
        OtherConfigField.BackupPurgeDays to backup(name = "purge_after_days"),
        OtherConfigField.BackupLimitDays to backup(name = "limit_days"),
        OtherConfigField.BackupDir to backup(name = "dir"),
        OtherConfigField.BackupChunkSize to backup(name = "process_chunk_size"),
        OtherConfigField.BackupTimeout to backup(name = "timeout"),
        OtherConfigField.AdminPrivileges to instance(name = "admin_privileges", options = PRIVILEGE_OPTIONS),
        OtherConfigField.ModeratorPrivileges to instance(name = "moderator_privileges", options = PRIVILEGE_OPTIONS),
    )

/** Where the dialect keeps the settings of the mailer, monitoring and other tabs. */
internal val SERVICE_WIRE_FIELDS: Map<ConfigField, WireField> =
    MAILER_TAB_FIELDS + MONITORING_TAB_FIELDS + OTHER_TAB_FIELDS

/** The email adapter module [name]. */
private fun adapter(name: String): ConfigValue = atom(name = "Swoosh.Adapters.$name")

/** The instance setting [name], offering [options] when it is a choice. */
private fun instance(
    name: String,
    options: Map<String, ConfigValue> = emptyMap(),
): WireField = dialect(key = ":instance", path = listOf(name), options = options)

/** The mailer setting [name], offering [options] when it is a choice. */
private fun mailer(
    name: String,
    options: Map<String, ConfigValue> = emptyMap(),
): WireField = dialect(key = "Pleroma.Emails.Mailer", path = listOf(name), options = options)

/** The account backup setting [name]. */
private fun backup(name: String): WireField = dialect(key = "Pleroma.User.Backup", path = listOf(name))

/** The metrics endpoint setting [name], offering [options] when it is a choice. */
private fun metrics(
    name: String,
    options: Map<String, ConfigValue> = emptyMap(),
): WireField =
    WireField(
        group = METRICS_GROUP,
        key = "Pleroma.Web.Endpoint.MetricsExporter",
        path = listOf(name),
        options = options,
    )
