package zone.thewired.droid.feature.admin.config

import androidx.annotation.StringRes
import zone.thewired.droid.core.protocol.admin.AuthConfigField
import zone.thewired.droid.core.protocol.admin.LimitConfigField
import zone.thewired.droid.core.protocol.admin.RateConfigField
import zone.thewired.droid.feature.admin.R

/** The sign-in tab. */
internal val AUTH_TAB: ConfigTab =
    ConfigTab(
        title = R.string.admin_config_tab_auth,
        rows =
            listOf(
                ConfigRow(field = AuthConfigField.TotpDigits, label = R.string.admin_config_auth_totp_digits),
                ConfigRow(field = AuthConfigField.TotpPeriod, label = R.string.admin_config_auth_totp_period),
                ConfigRow(field = AuthConfigField.BackupCodes, label = R.string.admin_config_auth_backup_codes),
                ConfigRow(
                    field = AuthConfigField.BackupCodeLength,
                    label = R.string.admin_config_auth_backup_code_length,
                ),
                ConfigRow(field = AuthConfigField.AuthTemplate, label = R.string.admin_config_auth_template),
                ConfigRow(field = AuthConfigField.AdminScopeEnforced, label = R.string.admin_config_auth_admin_scope),
                ConfigRow(
                    field = AuthConfigField.ConsumerTemplate,
                    label = R.string.admin_config_auth_consumer_template,
                ),
                ConfigRow(
                    field = AuthConfigField.ConsumerStrategies,
                    label = R.string.admin_config_auth_consumer_strategies,
                ),
                ConfigRow(field = AuthConfigField.TokenLifetime, label = R.string.admin_config_auth_token_lifetime),
                ConfigRow(
                    field = AuthConfigField.NewRefreshToken,
                    label = R.string.admin_config_auth_new_refresh_token,
                ),
                ConfigRow(field = AuthConfigField.CleanExpiredTokens, label = R.string.admin_config_auth_clean_tokens),
                ConfigRow(field = AuthConfigField.AdminTokenLifetime, label = R.string.admin_config_auth_admin_tokens),
                ConfigRow(field = AuthConfigField.BotTokenLifetime, label = R.string.admin_config_auth_bot_tokens),
                ConfigRow(field = AuthConfigField.UserTokenLifetime, label = R.string.admin_config_auth_user_tokens),
                ConfigRow(field = AuthConfigField.Ldap, label = R.string.admin_config_auth_ldap),
                ldapRow(field = AuthConfigField.LdapHost, label = R.string.admin_config_auth_ldap_host),
                ldapRow(field = AuthConfigField.LdapPort, label = R.string.admin_config_auth_ldap_port),
                ldapRow(field = AuthConfigField.LdapTls, label = R.string.admin_config_auth_ldap_tls),
                ldapRow(field = AuthConfigField.LdapTlsOptions, label = R.string.admin_config_auth_ldap_tls_options),
                ldapRow(field = AuthConfigField.LdapSsl, label = R.string.admin_config_auth_ldap_ssl),
                ldapRow(field = AuthConfigField.LdapSslOptions, label = R.string.admin_config_auth_ldap_ssl_options),
                ldapRow(field = AuthConfigField.LdapBase, label = R.string.admin_config_auth_ldap_base),
                ldapRow(field = AuthConfigField.LdapUid, label = R.string.admin_config_auth_ldap_uid),
                ldapRow(field = AuthConfigField.LdapCaCertFile, label = R.string.admin_config_auth_ldap_cacert),
                ldapRow(field = AuthConfigField.LdapMail, label = R.string.admin_config_auth_ldap_mail),
            ),
    )

/** The limits tab. */
internal val LIMITS_TAB: ConfigTab =
    ConfigTab(
        title = R.string.admin_config_tab_limits,
        rows =
            listOf(
                ConfigRow(field = LimitConfigField.PostLength, label = R.string.admin_config_limit_post),
                ConfigRow(field = LimitConfigField.RemotePostLength, label = R.string.admin_config_limit_remote_post),
                ConfigRow(field = LimitConfigField.DescriptionLength, label = R.string.admin_config_limit_description),
                ConfigRow(field = LimitConfigField.UploadSize, label = R.string.admin_config_limit_upload),
                ConfigRow(field = LimitConfigField.MediaPerPost, label = R.string.admin_config_limit_media),
                ConfigRow(field = LimitConfigField.PinnedPosts, label = R.string.admin_config_limit_pinned),
                ConfigRow(field = LimitConfigField.BioLength, label = R.string.admin_config_limit_bio),
                ConfigRow(field = LimitConfigField.NameLength, label = R.string.admin_config_limit_name),
                ConfigRow(field = LimitConfigField.ProfileFields, label = R.string.admin_config_limit_fields),
                ConfigRow(
                    field = LimitConfigField.RemoteProfileFields,
                    label = R.string.admin_config_limit_remote_fields,
                ),
                ConfigRow(field = LimitConfigField.FieldNameLength, label = R.string.admin_config_limit_field_name),
                ConfigRow(field = LimitConfigField.FieldValueLength, label = R.string.admin_config_limit_field_value),
                ConfigRow(field = LimitConfigField.AvatarSize, label = R.string.admin_config_limit_avatar),
                ConfigRow(field = LimitConfigField.BannerSize, label = R.string.admin_config_limit_banner),
                ConfigRow(field = LimitConfigField.ReportCommentLength, label = R.string.admin_config_limit_report),
                ConfigRow(field = LimitConfigField.EndorsedAccounts, label = R.string.admin_config_limit_endorsed),
            ),
    )

/** The rate limits tab. */
internal val RATES_TAB: ConfigTab =
    ConfigTab(
        title = R.string.admin_config_tab_rates,
        rows =
            listOf(
                ConfigRow(
                    field = RateConfigField.AccountConfirmationResend,
                    label = R.string.admin_config_rate_account_confirmation,
                ),
                ConfigRow(field = RateConfigField.ApRoutes, label = R.string.admin_config_rate_ap_routes),
                ConfigRow(field = RateConfigField.AppAccountCreation, label = R.string.admin_config_rate_app_account),
                ConfigRow(field = RateConfigField.Authentication, label = R.string.admin_config_rate_authentication),
                ConfigRow(field = RateConfigField.OauthAppCreation, label = R.string.admin_config_rate_oauth_app),
                ConfigRow(field = RateConfigField.RelationIdAction, label = R.string.admin_config_rate_relation),
                ConfigRow(field = RateConfigField.Search, label = R.string.admin_config_rate_search),
                ConfigRow(field = RateConfigField.StatusIdAction, label = R.string.admin_config_rate_status),
                ConfigRow(field = RateConfigField.StatusesActions, label = R.string.admin_config_rate_statuses),
                ConfigRow(field = RateConfigField.Timeline, label = R.string.admin_config_rate_timeline),
            ),
    )

/** A row of the directory sign-in, which needs its switch on. */
private fun ldapRow(
    field: AuthConfigField,
    @StringRes label: Int,
): ConfigRow = ConfigRow(field = field, label = label, parent = AuthConfigField.Ldap)
