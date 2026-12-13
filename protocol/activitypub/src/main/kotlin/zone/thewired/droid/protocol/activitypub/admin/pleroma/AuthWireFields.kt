package zone.thewired.droid.protocol.activitypub.admin.pleroma

import zone.thewired.droid.core.protocol.admin.AuthConfigField
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.LimitConfigField
import zone.thewired.droid.core.protocol.admin.RateConfigField

/** The two-factor settings of one-time codes. */
private const val TOTP = "totp"

/** The two-factor settings of backup codes. */
private const val BACKUP_CODES = "backup_codes"

/** Where the sign-in tab's settings live. */
private val SIGN_IN_TAB_FIELDS: Map<ConfigField, WireField> =
    mapOf(
        AuthConfigField.TotpDigits to mfa(kind = TOTP, name = "digits"),
        AuthConfigField.TotpPeriod to mfa(kind = TOTP, name = "period"),
        AuthConfigField.BackupCodes to mfa(kind = BACKUP_CODES, name = "number"),
        AuthConfigField.BackupCodeLength to mfa(kind = BACKUP_CODES, name = "length"),
        AuthConfigField.AuthTemplate to auth(name = "auth_template"),
        AuthConfigField.AdminScopeEnforced to auth(name = "enforce_oauth_admin_scope_usage"),
        AuthConfigField.ConsumerTemplate to auth(name = "oauth_consumer_template"),
        AuthConfigField.ConsumerStrategies to auth(name = "oauth_consumer_strategies"),
        AuthConfigField.TokenLifetime to oauth2(name = "token_expires_in"),
        AuthConfigField.NewRefreshToken to oauth2(name = "issue_new_refresh_token"),
        AuthConfigField.CleanExpiredTokens to oauth2(name = "clean_expired_tokens"),
        AuthConfigField.Ldap to ldap(name = "enabled"),
        AuthConfigField.LdapHost to ldap(name = "host"),
        AuthConfigField.LdapPort to ldap(name = "port"),
        AuthConfigField.LdapTls to ldap(name = "tls"),
        AuthConfigField.LdapTlsOptions to ldap(name = "tlsopts"),
        AuthConfigField.LdapSsl to ldap(name = "ssl"),
        AuthConfigField.LdapSslOptions to ldap(name = "sslopts"),
        AuthConfigField.LdapBase to ldap(name = "base"),
        AuthConfigField.LdapUid to ldap(name = "uid"),
        AuthConfigField.LdapCaCertFile to ldap(name = "cacertfile"),
        AuthConfigField.LdapMail to ldap(name = "mail"),
    )

/** Where the limits tab's settings live. */
private val LIMIT_TAB_FIELDS: Map<ConfigField, WireField> =
    mapOf(
        LimitConfigField.PostLength to instance(name = "limit"),
        LimitConfigField.RemotePostLength to instance(name = "remote_limit"),
        LimitConfigField.DescriptionLength to instance(name = "description_limit"),
        LimitConfigField.UploadSize to instance(name = "upload_limit"),
        LimitConfigField.MediaPerPost to instance(name = "max_media_attachments"),
        LimitConfigField.PinnedPosts to instance(name = "max_pinned_statuses"),
        LimitConfigField.BioLength to instance(name = "user_bio_length"),
        LimitConfigField.NameLength to instance(name = "user_name_length"),
        LimitConfigField.ProfileFields to instance(name = "max_account_fields"),
        LimitConfigField.RemoteProfileFields to instance(name = "max_remote_account_fields"),
        LimitConfigField.FieldNameLength to instance(name = "account_field_name_length"),
        LimitConfigField.FieldValueLength to instance(name = "account_field_value_length"),
        LimitConfigField.AvatarSize to instance(name = "avatar_upload_limit"),
        LimitConfigField.BannerSize to instance(name = "banner_upload_limit"),
        LimitConfigField.ReportCommentLength to instance(name = "max_report_comment_size"),
        LimitConfigField.EndorsedAccounts to instance(name = "max_endorsed_users"),
    )

/** Where the rate limits tab's settings live. */
private val RATE_TAB_FIELDS: Map<ConfigField, WireField> =
    mapOf(
        RateConfigField.AccountConfirmationResend to rate(name = "account_confirmation_resend"),
        RateConfigField.ApRoutes to rate(name = "ap_routes"),
        RateConfigField.AppAccountCreation to rate(name = "app_account_creation"),
        RateConfigField.Authentication to rate(name = "authentication"),
        RateConfigField.OauthAppCreation to rate(name = "oauth_app_creation"),
        RateConfigField.RelationIdAction to rate(name = "relation_id_action"),
        RateConfigField.Search to rate(name = "search"),
        RateConfigField.StatusIdAction to rate(name = "status_id_action"),
        RateConfigField.StatusesActions to rate(name = "statuses_actions"),
        RateConfigField.Timeline to rate(name = "timeline"),
    )

/** Where the dialect keeps the settings of the sign-in, limits and rate limits tabs. */
internal val AUTH_WIRE_FIELDS: Map<ConfigField, WireField> = SIGN_IN_TAB_FIELDS + LIMIT_TAB_FIELDS + RATE_TAB_FIELDS

/** The instance setting [name]. */
private fun instance(name: String): WireField = dialect(key = ":instance", path = listOf(name))

/** The two-factor setting [name] of the codes of [kind]. */
private fun mfa(
    kind: String,
    name: String,
): WireField = dialect(key = ":instance", path = listOf("multi_factor_authentication", kind, name))

/** The sign-in setting [name]. */
private fun auth(name: String): WireField = dialect(key = ":auth", path = listOf(name))

/** The token setting [name]. */
private fun oauth2(name: String): WireField = dialect(key = ":oauth2", path = listOf(name))

/** The directory setting [name]. */
private fun ldap(name: String): WireField = dialect(key = ":ldap", path = listOf(name))

/** The rate limit [name]. */
private fun rate(name: String): WireField = dialect(key = ":rate_limit", path = listOf(name))
