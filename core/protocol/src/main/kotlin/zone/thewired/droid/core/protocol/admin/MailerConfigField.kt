package zone.thewired.droid.core.protocol.admin

/** The settings of the mailer tab: whether the server sends email, and through which service. */
public enum class MailerConfigField(
    override val kind: ConfigKind,
) : ConfigField {
    /** The address of the logo that emails show. */
    Logo(ConfigKind.Text),

    /** Whether the server sends email. */
    Enabled(ConfigKind.Flag),

    /** The service that sends the email. */
    Adapter(ConfigKind.Choice),

    /** The API key of the email service. */
    ApiKey(ConfigKind.Secret),

    /** The access key of the email service. */
    AccessKey(ConfigKind.Secret),

    /** The access token of the email service. */
    AccessToken(ConfigKind.Secret),

    /** The user name the server signs in to the email service with. */
    Username(ConfigKind.Text),

    /** The password the server signs in to the email service with. */
    Password(ConfigKind.Secret),

    /** The secret of the email service. */
    Secret(ConfigKind.Secret),

    /** When the server signs in to the SMTP relay. */
    Auth(ConfigKind.Choice),

    /** The SMTP server that takes the email. */
    Relay(ConfigKind.Text),

    /** Whether SMTP runs over SSL. */
    Ssl(ConfigKind.Flag),

    /** When SMTP is upgraded with STARTTLS. */
    Tls(ConfigKind.Choice),

    /** The port of the SMTP server. */
    Port(ConfigKind.Whole),

    /** The server's id at the email service. */
    ServerId(ConfigKind.Text),

    /** The region of the email service. */
    Region(ConfigKind.Text),

    /** The domain the email service sends for. */
    Domain(ConfigKind.Text),

    /** Where the sendmail command is. */
    CmdPath(ConfigKind.Text),

    /** The arguments sendmail is run with. */
    CmdArgs(ConfigKind.Text),

    /** Whether the sendmail command is qmail's. */
    Qmail(ConfigKind.Flag),

    /** How many times sending over SMTP is tried again. */
    Retries(ConfigKind.Whole),
}
