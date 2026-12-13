package zone.thewired.droid.core.protocol.admin

/** The settings of the rate limits tab: how many requests of each sort fit in a window of time. */
public enum class RateConfigField(
    override val kind: ConfigKind,
) : ConfigField {
    /** Asking for the confirmation email again. */
    AccountConfirmationResend(ConfigKind.Rate),

    /** Requests from other servers. */
    ApRoutes(ConfigKind.Rate),

    /** Creating accounts through an app. */
    AppAccountCreation(ConfigKind.Rate),

    /** Trying to sign in. */
    Authentication(ConfigKind.Rate),

    /** Registering apps. */
    OauthAppCreation(ConfigKind.Rate),

    /** Following, blocking and muting one account. */
    RelationIdAction(ConfigKind.Rate),

    /** Searching. */
    Search(ConfigKind.Rate),

    /** Acting on one post. */
    StatusIdAction(ConfigKind.Rate),

    /** Posting and acting on posts. */
    StatusesActions(ConfigKind.Rate),

    /** Loading timelines. */
    Timeline(ConfigKind.Rate),
}
