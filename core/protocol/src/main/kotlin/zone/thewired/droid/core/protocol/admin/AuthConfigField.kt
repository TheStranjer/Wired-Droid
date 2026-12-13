package zone.thewired.droid.core.protocol.admin

/** The settings of the sign-in tab: two-factor codes, OAuth templates and tokens, and LDAP. */
public enum class AuthConfigField(
    override val kind: ConfigKind,
) : ConfigField {
    /** How many digits a two-factor code has. */
    TotpDigits(ConfigKind.Whole),

    /** How many seconds a two-factor code lasts. */
    TotpPeriod(ConfigKind.Whole),

    /** How many backup codes an account is given. */
    BackupCodes(ConfigKind.Whole),

    /** How many characters a backup code has. */
    BackupCodeLength(ConfigKind.Whole),

    /** The page template of the sign-in form. */
    AuthTemplate(ConfigKind.Text),

    /** Whether admin actions need a token with the admin scope. */
    AdminScopeEnforced(ConfigKind.Flag),

    /** The page template of signing in through an external provider. */
    ConsumerTemplate(ConfigKind.Text),

    /** The external providers accounts can sign in through. */
    ConsumerStrategies(ConfigKind.TextList),

    /** How many seconds a token lasts. */
    TokenLifetime(ConfigKind.Whole),

    /** Whether refreshing a token also replaces the refresh token. */
    NewRefreshToken(ConfigKind.Flag),

    /** Whether expired tokens are deleted. */
    CleanExpiredTokens(ConfigKind.Flag),

    /** How many seconds an admin's token lasts. */
    AdminTokenLifetime(ConfigKind.Whole),

    /** How many seconds a bot's token lasts. */
    BotTokenLifetime(ConfigKind.Whole),

    /** How many seconds a user's token lasts. */
    UserTokenLifetime(ConfigKind.Whole),

    /** Whether accounts sign in through an LDAP directory. */
    Ldap(ConfigKind.Flag),

    /** The host of the LDAP server. */
    LdapHost(ConfigKind.Text),

    /** The port of the LDAP server. */
    LdapPort(ConfigKind.Whole),

    /** Whether the LDAP connection is upgraded with STARTTLS. */
    LdapTls(ConfigKind.Flag),

    /** The options of the STARTTLS upgrade. */
    LdapTlsOptions(ConfigKind.TextMap),

    /** Whether the LDAP connection uses SSL from the start. */
    LdapSsl(ConfigKind.Flag),

    /** The options of the SSL connection. */
    LdapSslOptions(ConfigKind.TextMap),

    /** The base DN accounts are looked up under. */
    LdapBase(ConfigKind.Text),

    /** The attribute holding an account's user id. */
    LdapUid(ConfigKind.Text),

    /** The file of the certificate authority that signed the LDAP server's certificate. */
    LdapCaCertFile(ConfigKind.Text),

    /** The attribute holding an account's email address. */
    LdapMail(ConfigKind.Text),
}
