package zone.thewired.droid.feature.admin.config

import androidx.annotation.StringRes
import zone.thewired.droid.core.protocol.admin.MailerConfigField
import zone.thewired.droid.core.protocol.admin.MonitoringConfigField
import zone.thewired.droid.core.protocol.admin.OtherConfigField
import zone.thewired.droid.feature.admin.R

/** The mailer tab: the logo, the switch, and everything the switch turns on. */
internal val MAILER_TAB: ConfigTab =
    ConfigTab(
        title = R.string.admin_config_tab_mailer,
        rows =
            listOf(
                ConfigRow(field = MailerConfigField.Logo, label = R.string.admin_config_mailer_logo),
                ConfigRow(field = MailerConfigField.Enabled, label = R.string.admin_config_mailer_enabled),
                mailerRow(field = MailerConfigField.Adapter, label = R.string.admin_config_mailer_adapter),
                mailerRow(field = MailerConfigField.ApiKey, label = R.string.admin_config_mailer_api_key),
                mailerRow(field = MailerConfigField.AccessKey, label = R.string.admin_config_mailer_access_key),
                mailerRow(field = MailerConfigField.AccessToken, label = R.string.admin_config_mailer_access_token),
                mailerRow(field = MailerConfigField.Username, label = R.string.admin_config_mailer_username),
                mailerRow(field = MailerConfigField.Password, label = R.string.admin_config_mailer_password),
                mailerRow(field = MailerConfigField.Secret, label = R.string.admin_config_mailer_secret),
                mailerRow(field = MailerConfigField.Auth, label = R.string.admin_config_mailer_auth),
                mailerRow(field = MailerConfigField.Relay, label = R.string.admin_config_mailer_relay),
                mailerRow(field = MailerConfigField.Ssl, label = R.string.admin_config_mailer_ssl),
                mailerRow(field = MailerConfigField.Tls, label = R.string.admin_config_mailer_tls),
                mailerRow(field = MailerConfigField.Port, label = R.string.admin_config_mailer_port),
                mailerRow(field = MailerConfigField.ServerId, label = R.string.admin_config_mailer_server_id),
                mailerRow(field = MailerConfigField.Region, label = R.string.admin_config_mailer_region),
                mailerRow(field = MailerConfigField.Domain, label = R.string.admin_config_mailer_domain),
                mailerRow(field = MailerConfigField.CmdPath, label = R.string.admin_config_mailer_cmd_path),
                mailerRow(field = MailerConfigField.CmdArgs, label = R.string.admin_config_mailer_cmd_args),
                mailerRow(field = MailerConfigField.Qmail, label = R.string.admin_config_mailer_qmail),
                mailerRow(field = MailerConfigField.Retries, label = R.string.admin_config_mailer_retries),
            ),
    )

/** The monitoring tab. */
internal val MONITORING_TAB: ConfigTab =
    ConfigTab(
        title = R.string.admin_config_tab_monitoring,
        rows =
            listOf(
                ConfigRow(
                    field = MonitoringConfigField.NewUsersDigest,
                    label = R.string.admin_config_monitoring_digest,
                ),
                ConfigRow(
                    field = MonitoringConfigField.Healthcheck,
                    label = R.string.admin_config_monitoring_healthcheck,
                ),
                ConfigRow(field = MonitoringConfigField.Metrics, label = R.string.admin_config_monitoring_metrics),
                metricsRow(
                    field = MonitoringConfigField.MetricsAuth,
                    label = R.string.admin_config_monitoring_metrics_auth,
                ),
                metricsRow(
                    field = MonitoringConfigField.MetricsPath,
                    label = R.string.admin_config_monitoring_metrics_path,
                ),
                metricsRow(
                    field = MonitoringConfigField.MetricsFormat,
                    label = R.string.admin_config_monitoring_metrics_format,
                ),
                metricsRow(
                    field = MonitoringConfigField.MetricsIpWhitelist,
                    label = R.string.admin_config_monitoring_metrics_ips,
                ),
            ),
    )

/** The other tab: static files, the profile directory, account backups and staff privileges. */
internal val OTHER_TAB: ConfigTab =
    ConfigTab(
        title = R.string.admin_config_tab_other,
        rows =
            listOf(
                ConfigRow(field = OtherConfigField.StaticDir, label = R.string.admin_config_other_static_dir),
                ConfigRow(
                    field = OtherConfigField.ProfileDirectory,
                    label = R.string.admin_config_other_profile_directory,
                ),
                ConfigRow(
                    field = OtherConfigField.ReportStripStatus,
                    label = R.string.admin_config_other_strip_reports,
                ),
                ConfigRow(field = OtherConfigField.BackupPurgeDays, label = R.string.admin_config_other_backup_purge),
                ConfigRow(field = OtherConfigField.BackupLimitDays, label = R.string.admin_config_other_backup_limit),
                ConfigRow(field = OtherConfigField.BackupDir, label = R.string.admin_config_other_backup_dir),
                ConfigRow(field = OtherConfigField.BackupChunkSize, label = R.string.admin_config_other_backup_chunk),
                ConfigRow(field = OtherConfigField.BackupTimeout, label = R.string.admin_config_other_backup_timeout),
                ConfigRow(
                    field = OtherConfigField.AdminPrivileges,
                    label = R.string.admin_config_other_admin_privileges,
                ),
                ConfigRow(
                    field = OtherConfigField.ModeratorPrivileges,
                    label = R.string.admin_config_other_moderator_privileges,
                ),
            ),
    )

/** A row of sending email, which needs its switch on. */
private fun mailerRow(
    field: MailerConfigField,
    @StringRes label: Int,
): ConfigRow = ConfigRow(field = field, label = label, parent = MailerConfigField.Enabled)

/** A row of the metrics endpoint, which needs its switch on. */
private fun metricsRow(
    field: MonitoringConfigField,
    @StringRes label: Int,
): ConfigRow = ConfigRow(field = field, label = label, parent = MonitoringConfigField.Metrics)
