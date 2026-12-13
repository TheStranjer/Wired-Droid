package zone.thewired.droid.protocol.activitypub.admin.pleroma

import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.protocol.admin.InstanceConfigField
import zone.thewired.droid.core.protocol.admin.RegistrationConfigField

/** The subkey of everything on this server. */
private const val LOCAL = "local"

/** The subkey that turns a feature on. */
private const val ENABLED = "enabled"

/** The welcome settings of the direct message. */
private const val DIRECT_MESSAGE = "direct_message"

/** The welcome settings of the chat message. */
private const val CHAT_MESSAGE = "chat_message"

/** The welcome settings of the email. */
private const val WELCOME_MAIL = "email"

/** Who may be told to search only local content, by option name. */
private val LOCAL_ONLY_OPTIONS: Map<String, ConfigValue> =
    mapOf(
        "unauthenticated" to atom(name = ":unauthenticated"),
        "all" to atom(name = ":all"),
        "off" to ConfigValue.Flag(isOn = false),
    )

/** The link preview formats, by option name. */
private val PROVIDER_OPTIONS: Map<String, ConfigValue> =
    mapOf(
        "opengraph" to atom(name = "Pleroma.Web.Metadata.Providers.OpenGraph"),
        "twitter_card" to atom(name = "Pleroma.Web.Metadata.Providers.TwitterCard"),
    )

/** The kinds of captcha, by option name. */
private val CAPTCHA_OPTIONS: Map<String, ConfigValue> =
    mapOf(
        "native" to atom(name = "Pleroma.Captcha.Native"),
        "kocaptcha" to atom(name = "Pleroma.Captcha.Kocaptcha"),
    )

/** Where the instance tab's settings live. */
private val INSTANCE_TAB_FIELDS: Map<ConfigField, WireField> =
    mapOf(
        InstanceConfigField.Name to instance(name = "name"),
        InstanceConfigField.ContactUsername to instance(name = "contact_username"),
        InstanceConfigField.Email to instance(name = "email"),
        InstanceConfigField.Description to instance(name = "description"),
        InstanceConfigField.ShortDescription to instance(name = "short_description"),
        InstanceConfigField.StatusPage to instance(name = "status_page"),
        InstanceConfigField.Languages to instance(name = "languages"),
        InstanceConfigField.Favicon to instance(name = "favicon"),
        InstanceConfigField.Thumbnail to instance(name = "instance_thumbnail"),
        InstanceConfigField.Background to instance(name = "background_image"),
        InstanceConfigField.MetadataProviders to metadata(name = "providers").copy(options = PROVIDER_OPTIONS),
        InstanceConfigField.UnfurlNsfw to metadata(name = "unfurl_nsfw"),
        InstanceConfigField.Public to instance(name = "public"),
        InstanceConfigField.LocalContentOnly to
            instance(name = "limit_to_local_content").copy(options = LOCAL_ONLY_OPTIONS),
        InstanceConfigField.SignedOutLocalTimeline to restricted(kind = "timelines", origin = LOCAL),
        InstanceConfigField.SignedOutFederatedTimeline to restricted(kind = "timelines", origin = "federated"),
        InstanceConfigField.SignedOutLocalProfiles to restricted(kind = "profiles", origin = LOCAL),
        InstanceConfigField.SignedOutRemoteProfiles to restricted(kind = "profiles", origin = "remote"),
        InstanceConfigField.SignedOutLocalPosts to restricted(kind = "activities", origin = LOCAL),
        InstanceConfigField.SignedOutRemotePosts to restricted(kind = "activities", origin = "remote"),
    )

/** Where the registrations tab's settings live. */
private val REGISTRATION_TAB_FIELDS: Map<ConfigField, WireField> =
    mapOf(
        RegistrationConfigField.Open to instance(name = "registrations_open"),
        RegistrationConfigField.Invites to instance(name = "invites_enabled"),
        RegistrationConfigField.BirthdayRequired to instance(name = "birthday_required"),
        RegistrationConfigField.MinimumAge to instance(name = "birthday_min_age"),
        RegistrationConfigField.ActivationRequired to instance(name = "account_activation_required"),
        RegistrationConfigField.ApprovalRequired to instance(name = "account_approval_required"),
        RegistrationConfigField.Captcha to captcha(name = ENABLED),
        RegistrationConfigField.CaptchaMethod to captcha(name = "method").copy(options = CAPTCHA_OPTIONS),
        RegistrationConfigField.CaptchaLifetime to captcha(name = "seconds_valid"),
        RegistrationConfigField.KocaptchaEndpoint to
            dialect(key = "Pleroma.Captcha.Kocaptcha", path = listOf("endpoint")),
        RegistrationConfigField.AutofollowedBy to instance(name = "autofollowed_nicknames"),
        RegistrationConfigField.Autofollowing to instance(name = "autofollowing_nicknames"),
        RegistrationConfigField.WelcomeMessage to welcome(kind = DIRECT_MESSAGE, name = ENABLED),
        RegistrationConfigField.WelcomeMessageSender to welcome(kind = DIRECT_MESSAGE, name = "sender_nickname"),
        RegistrationConfigField.WelcomeMessageText to welcome(kind = DIRECT_MESSAGE, name = "message"),
        RegistrationConfigField.WelcomeChat to welcome(kind = CHAT_MESSAGE, name = ENABLED),
        RegistrationConfigField.WelcomeChatSender to welcome(kind = CHAT_MESSAGE, name = "sender_nickname"),
        RegistrationConfigField.WelcomeChatText to welcome(kind = CHAT_MESSAGE, name = "message"),
        RegistrationConfigField.WelcomeEmail to welcome(kind = WELCOME_MAIL, name = ENABLED),
        RegistrationConfigField.WelcomeEmailSender to welcome(kind = WELCOME_MAIL, name = "sender"),
        RegistrationConfigField.WelcomeEmailSubject to welcome(kind = WELCOME_MAIL, name = "subject"),
        RegistrationConfigField.WelcomeEmailBody to welcome(kind = WELCOME_MAIL, name = "html"),
        RegistrationConfigField.BlockedEmailDomains to
            dialect(key = "Pleroma.User", path = listOf("email_blacklist")),
    )

/** Where the dialect keeps the settings of the instance and registrations tabs. */
internal val INSTANCE_WIRE_FIELDS: Map<ConfigField, WireField> = INSTANCE_TAB_FIELDS + REGISTRATION_TAB_FIELDS

/** The instance setting [name]. */
private fun instance(name: String): WireField = dialect(key = ":instance", path = listOf(name))

/** The link preview setting [name]. */
private fun metadata(name: String): WireField = dialect(key = "Pleroma.Web.Metadata", path = listOf(name))

/** The captcha setting [name]. */
private fun captcha(name: String): WireField = dialect(key = "Pleroma.Captcha", path = listOf(name))

/** The switch hiding the [kind] of [origin] from signed-out readers. */
private fun restricted(
    kind: String,
    origin: String,
): WireField = dialect(key = ":restrict_unauthenticated", path = listOf(kind, origin), options = PRIVATE_SWITCH_OPTIONS)

/** The setting [name] of the welcome of [kind]. */
private fun welcome(
    kind: String,
    name: String,
): WireField = dialect(key = ":welcome", path = listOf(kind, name))
