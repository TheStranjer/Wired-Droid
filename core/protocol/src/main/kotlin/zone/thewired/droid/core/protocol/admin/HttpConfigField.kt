package zone.thewired.droid.core.protocol.admin

/** The settings of the HTTP tab: outgoing requests, security headers and web push keys. */
public enum class HttpConfigField(
    override val kind: ConfigKind,
) : ConfigField {
    /** The proxy outgoing requests go through. */
    ProxyUrl(ConfigKind.Text),

    /** Whether outgoing requests name a user agent. */
    SendUserAgent(ConfigKind.Flag),

    /** The user agent outgoing requests name. */
    UserAgent(ConfigKind.Text),

    /** The TLS versions outgoing requests may use. */
    TlsVersions(ConfigKind.Choices),

    /** Whether security headers are sent. */
    SecurityHeaders(ConfigKind.Flag),

    /** Whether strict transport security is asked for. */
    Sts(ConfigKind.Flag),

    /** How many seconds strict transport security lasts. */
    StsMaxAge(ConfigKind.Whole),

    /** How many seconds certificate transparency is expected for. */
    CtMaxAge(ConfigKind.Whole),

    /** What browsers may say about where they came from. */
    ReferrerPolicy(ConfigKind.Text),

    /** Whether pages may evaluate scripts from text. */
    UnsafeEval(ConfigKind.Flag),

    /** Where browsers report broken content security policy. */
    ReportUrl(ConfigKind.Text),

    /** The contact address given to web push services. */
    VapidSubject(ConfigKind.Text),

    /** The public key of web push. */
    VapidPublicKey(ConfigKind.Text),

    /** The private key of web push. */
    VapidPrivateKey(ConfigKind.Secret),
}
