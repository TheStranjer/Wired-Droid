package zone.thewired.droid.core.protocol.admin

/** The settings of the registrations tab: who may sign up and how newcomers are welcomed. */
public enum class RegistrationConfigField(
    override val kind: ConfigKind,
) : ConfigField {
    /** Whether anyone may sign up. */
    Open(ConfigKind.Flag),

    /** Whether an invite lets someone sign up while sign-ups are closed. */
    Invites(ConfigKind.Flag),

    /** Whether signing up asks for a birthday. */
    BirthdayRequired(ConfigKind.Flag),

    /** The youngest age that may sign up. */
    MinimumAge(ConfigKind.Whole),

    /** Whether a new account must confirm its email address. */
    ActivationRequired(ConfigKind.Flag),

    /** Whether an admin must approve each sign-up. */
    ApprovalRequired(ConfigKind.Flag),

    /** Whether signing up asks to solve a captcha. */
    Captcha(ConfigKind.Flag),

    /** Which kind of captcha is asked. */
    CaptchaMethod(ConfigKind.Choice),

    /** How many seconds a captcha stays valid. */
    CaptchaLifetime(ConfigKind.Whole),

    /** The address of the Kocaptcha service. */
    KocaptchaEndpoint(ConfigKind.Text),

    /** The accounts every new account follows. */
    AutofollowedBy(ConfigKind.TextList),

    /** The accounts that follow every new account. */
    Autofollowing(ConfigKind.TextList),

    /** Whether newcomers get a direct message. */
    WelcomeMessage(ConfigKind.Flag),

    /** The account the welcome direct message comes from. */
    WelcomeMessageSender(ConfigKind.Text),

    /** What the welcome direct message says. */
    WelcomeMessageText(ConfigKind.LongText),

    /** Whether newcomers get a chat message. */
    WelcomeChat(ConfigKind.Flag),

    /** The account the welcome chat message comes from. */
    WelcomeChatSender(ConfigKind.Text),

    /** What the welcome chat message says. */
    WelcomeChatText(ConfigKind.LongText),

    /** Whether newcomers get an email. */
    WelcomeEmail(ConfigKind.Flag),

    /** The name and address the welcome email comes from. */
    WelcomeEmailSender(ConfigKind.TextPair),

    /** The subject of the welcome email. */
    WelcomeEmailSubject(ConfigKind.Text),

    /** The HTML body of the welcome email. */
    WelcomeEmailBody(ConfigKind.LongText),

    /** The email domains that may not sign up. */
    BlockedEmailDomains(ConfigKind.TextList),
}
