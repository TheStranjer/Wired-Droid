package zone.thewired.droid.feature.admin.config

import zone.thewired.droid.core.protocol.admin.InstanceConfigField
import zone.thewired.droid.core.protocol.admin.RegistrationConfigField
import zone.thewired.droid.feature.admin.R

/** The instance tab. */
internal val INSTANCE_TAB: ConfigTab =
    ConfigTab(
        title = R.string.admin_config_tab_instance,
        rows =
            listOf(
                ConfigRow(field = InstanceConfigField.Name, label = R.string.admin_config_instance_name),
                ConfigRow(field = InstanceConfigField.ContactUsername, label = R.string.admin_config_instance_contact),
                ConfigRow(field = InstanceConfigField.Email, label = R.string.admin_config_instance_email),
                ConfigRow(field = InstanceConfigField.Description, label = R.string.admin_config_instance_description),
                ConfigRow(
                    field = InstanceConfigField.ShortDescription,
                    label = R.string.admin_config_instance_short_description,
                ),
                ConfigRow(field = InstanceConfigField.StatusPage, label = R.string.admin_config_instance_status_page),
                ConfigRow(field = InstanceConfigField.Languages, label = R.string.admin_config_instance_languages),
                ConfigRow(field = InstanceConfigField.Favicon, label = R.string.admin_config_instance_favicon),
                ConfigRow(field = InstanceConfigField.Thumbnail, label = R.string.admin_config_instance_thumbnail),
                ConfigRow(field = InstanceConfigField.Background, label = R.string.admin_config_instance_background),
                ConfigRow(
                    field = InstanceConfigField.MetadataProviders,
                    label = R.string.admin_config_instance_metadata,
                ),
                ConfigRow(field = InstanceConfigField.UnfurlNsfw, label = R.string.admin_config_instance_unfurl_nsfw),
                ConfigRow(field = InstanceConfigField.Public, label = R.string.admin_config_instance_public),
                ConfigRow(
                    field = InstanceConfigField.LocalContentOnly,
                    label = R.string.admin_config_instance_local_only,
                ),
                ConfigRow(
                    field = InstanceConfigField.SignedOutLocalTimeline,
                    label = R.string.admin_config_instance_local_timeline,
                ),
                ConfigRow(
                    field = InstanceConfigField.SignedOutFederatedTimeline,
                    label = R.string.admin_config_instance_federated_timeline,
                ),
                ConfigRow(
                    field = InstanceConfigField.SignedOutLocalProfiles,
                    label = R.string.admin_config_instance_local_profiles,
                ),
                ConfigRow(
                    field = InstanceConfigField.SignedOutRemoteProfiles,
                    label = R.string.admin_config_instance_remote_profiles,
                ),
                ConfigRow(
                    field = InstanceConfigField.SignedOutLocalPosts,
                    label = R.string.admin_config_instance_local_posts,
                ),
                ConfigRow(
                    field = InstanceConfigField.SignedOutRemotePosts,
                    label = R.string.admin_config_instance_remote_posts,
                ),
            ),
    )

/** The registrations tab. */
internal val REGISTRATIONS_TAB: ConfigTab =
    ConfigTab(
        title = R.string.admin_config_tab_registrations,
        rows =
            listOf(
                ConfigRow(field = RegistrationConfigField.Open, label = R.string.admin_config_registrations_open),
                ConfigRow(
                    field = RegistrationConfigField.Invites,
                    label = R.string.admin_config_registrations_invites,
                    parent = RegistrationConfigField.Open,
                    isParentInverted = true,
                ),
                ConfigRow(
                    field = RegistrationConfigField.BirthdayRequired,
                    label = R.string.admin_config_registrations_birthday,
                ),
                ConfigRow(
                    field = RegistrationConfigField.MinimumAge,
                    label = R.string.admin_config_registrations_min_age,
                    parent = RegistrationConfigField.BirthdayRequired,
                ),
                ConfigRow(
                    field = RegistrationConfigField.ActivationRequired,
                    label = R.string.admin_config_registrations_activation,
                ),
                ConfigRow(
                    field = RegistrationConfigField.ApprovalRequired,
                    label = R.string.admin_config_registrations_approval,
                ),
                ConfigRow(field = RegistrationConfigField.Captcha, label = R.string.admin_config_registrations_captcha),
                ConfigRow(
                    field = RegistrationConfigField.CaptchaMethod,
                    label = R.string.admin_config_registrations_captcha_method,
                    parent = RegistrationConfigField.Captcha,
                ),
                ConfigRow(
                    field = RegistrationConfigField.CaptchaLifetime,
                    label = R.string.admin_config_registrations_captcha_lifetime,
                    parent = RegistrationConfigField.Captcha,
                ),
                ConfigRow(
                    field = RegistrationConfigField.KocaptchaEndpoint,
                    label = R.string.admin_config_registrations_kocaptcha,
                ),
                ConfigRow(
                    field = RegistrationConfigField.AutofollowedBy,
                    label = R.string.admin_config_registrations_autofollowed,
                ),
                ConfigRow(
                    field = RegistrationConfigField.Autofollowing,
                    label = R.string.admin_config_registrations_autofollowing,
                ),
                ConfigRow(
                    field = RegistrationConfigField.WelcomeMessage,
                    label = R.string.admin_config_registrations_welcome_message,
                ),
                ConfigRow(
                    field = RegistrationConfigField.WelcomeMessageSender,
                    label = R.string.admin_config_registrations_welcome_message_sender,
                    parent = RegistrationConfigField.WelcomeMessage,
                ),
                ConfigRow(
                    field = RegistrationConfigField.WelcomeMessageText,
                    label = R.string.admin_config_registrations_welcome_message_text,
                    parent = RegistrationConfigField.WelcomeMessage,
                ),
                ConfigRow(
                    field = RegistrationConfigField.WelcomeChat,
                    label = R.string.admin_config_registrations_welcome_chat,
                ),
                ConfigRow(
                    field = RegistrationConfigField.WelcomeChatSender,
                    label = R.string.admin_config_registrations_welcome_chat_sender,
                    parent = RegistrationConfigField.WelcomeChat,
                ),
                ConfigRow(
                    field = RegistrationConfigField.WelcomeChatText,
                    label = R.string.admin_config_registrations_welcome_chat_text,
                    parent = RegistrationConfigField.WelcomeChat,
                ),
                ConfigRow(
                    field = RegistrationConfigField.WelcomeEmail,
                    label = R.string.admin_config_registrations_welcome_email,
                ),
                ConfigRow(
                    field = RegistrationConfigField.WelcomeEmailSender,
                    label = R.string.admin_config_registrations_welcome_email_sender,
                    parent = RegistrationConfigField.WelcomeEmail,
                    labels = PairLabels.NameAddress,
                ),
                ConfigRow(
                    field = RegistrationConfigField.WelcomeEmailSubject,
                    label = R.string.admin_config_registrations_welcome_email_subject,
                    parent = RegistrationConfigField.WelcomeEmail,
                ),
                ConfigRow(
                    field = RegistrationConfigField.WelcomeEmailBody,
                    label = R.string.admin_config_registrations_welcome_email_body,
                    parent = RegistrationConfigField.WelcomeEmail,
                ),
                ConfigRow(
                    field = RegistrationConfigField.BlockedEmailDomains,
                    label = R.string.admin_config_registrations_blocked_domains,
                ),
            ),
    )
