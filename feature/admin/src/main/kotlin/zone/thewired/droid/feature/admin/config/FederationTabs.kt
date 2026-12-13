package zone.thewired.droid.feature.admin.config

import androidx.annotation.StringRes
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.FederationConfigField
import zone.thewired.droid.core.protocol.admin.HttpConfigField
import zone.thewired.droid.core.protocol.admin.MrfConfigField
import zone.thewired.droid.feature.admin.R

/** The federation tab. */
internal val FEDERATION_TAB: ConfigTab =
    ConfigTab(
        title = R.string.admin_config_tab_federation,
        rows =
            listOf(
                ConfigRow(
                    field = FederationConfigField.Federating,
                    label = R.string.admin_config_federation_federating,
                ),
                ConfigRow(
                    field = FederationConfigField.ExternalUserSync,
                    label = R.string.admin_config_federation_user_sync,
                ),
                domainRow(
                    field = FederationConfigField.QuarantinedInstances,
                    label = R.string.admin_config_federation_quarantined,
                ),
                domainRow(
                    field = FederationConfigField.RejectedInstances,
                    label = R.string.admin_config_federation_rejected,
                ),
                ConfigRow(
                    field = FederationConfigField.UnfollowBlocked,
                    label = R.string.admin_config_federation_unfollow_blocked,
                ),
                ConfigRow(
                    field = FederationConfigField.OutgoingBlocks,
                    label = R.string.admin_config_federation_outgoing_blocks,
                ),
                ConfigRow(
                    field = FederationConfigField.BlockersVisible,
                    label = R.string.admin_config_federation_blockers_visible,
                ),
                ConfigRow(
                    field = FederationConfigField.FollowHandshakeTimeout,
                    label = R.string.admin_config_federation_handshake,
                ),
                ConfigRow(
                    field = FederationConfigField.NoteRepliesLimit,
                    label = R.string.admin_config_federation_replies_limit,
                ),
                ConfigRow(
                    field = FederationConfigField.IncomingRepliesDepth,
                    label = R.string.admin_config_federation_replies_depth,
                ),
                ConfigRow(
                    field = FederationConfigField.ReachabilityTimeout,
                    label = R.string.admin_config_federation_reachability,
                ),
                ConfigRow(field = FederationConfigField.AllowRelay, label = R.string.admin_config_federation_relay),
                ConfigRow(
                    field = FederationConfigField.SignedFetches,
                    label = R.string.admin_config_federation_signed_fetches,
                ),
                ConfigRow(
                    field = FederationConfigField.AuthorizedFetch,
                    label = R.string.admin_config_federation_authorized_fetch,
                ),
                ConfigRow(field = FederationConfigField.ClientApi, label = R.string.admin_config_federation_client_api),
            ),
    )

/** The MRF tab: the message rewrite policies and their lists. */
internal val MRF_TAB: ConfigTab =
    ConfigTab(
        title = R.string.admin_config_tab_mrf,
        rows =
            listOf(
                ConfigRow(field = MrfConfigField.Policies, label = R.string.admin_config_mrf_policies),
                ConfigRow(field = MrfConfigField.Transparency, label = R.string.admin_config_mrf_transparency),
                domainRow(field = MrfConfigField.Accept, label = R.string.admin_config_mrf_accept),
                domainRow(field = MrfConfigField.Reject, label = R.string.admin_config_mrf_reject),
                domainRow(field = MrfConfigField.RejectDeletes, label = R.string.admin_config_mrf_reject_deletes),
                domainRow(field = MrfConfigField.MediaRemoval, label = R.string.admin_config_mrf_media_removal),
                domainRow(field = MrfConfigField.MediaNsfw, label = R.string.admin_config_mrf_media_nsfw),
                domainRow(field = MrfConfigField.AvatarRemoval, label = R.string.admin_config_mrf_avatar_removal),
                domainRow(field = MrfConfigField.BannerRemoval, label = R.string.admin_config_mrf_banner_removal),
                domainRow(
                    field = MrfConfigField.BackgroundRemoval,
                    label = R.string.admin_config_mrf_background_removal,
                ),
                domainRow(field = MrfConfigField.ReportRemoval, label = R.string.admin_config_mrf_report_removal),
                domainRow(
                    field = MrfConfigField.FederatedTimelineRemoval,
                    label = R.string.admin_config_mrf_ftl_removal,
                ),
                domainRow(field = MrfConfigField.FollowersOnly, label = R.string.admin_config_mrf_followers_only),
                ConfigRow(field = MrfConfigField.KeywordReject, label = R.string.admin_config_mrf_keyword_reject),
                ConfigRow(field = MrfConfigField.KeywordUnlisted, label = R.string.admin_config_mrf_keyword_unlisted),
                ConfigRow(
                    field = MrfConfigField.KeywordReplace,
                    label = R.string.admin_config_mrf_keyword_replace,
                    labels = PairLabels.PatternReplacement,
                ),
                ConfigRow(field = MrfConfigField.HellthreadDelist, label = R.string.admin_config_mrf_hellthread_delist),
                ConfigRow(field = MrfConfigField.HellthreadReject, label = R.string.admin_config_mrf_hellthread_reject),
                ConfigRow(field = MrfConfigField.AgeThreshold, label = R.string.admin_config_mrf_age_threshold),
                ConfigRow(field = MrfConfigField.AgeActions, label = R.string.admin_config_mrf_age_actions),
                ConfigRow(field = MrfConfigField.HashtagSensitive, label = R.string.admin_config_mrf_hashtag_sensitive),
                ConfigRow(field = MrfConfigField.HashtagReject, label = R.string.admin_config_mrf_hashtag_reject),
                ConfigRow(field = MrfConfigField.HashtagUnlisted, label = R.string.admin_config_mrf_hashtag_unlisted),
            ),
    )

/** The HTTP tab. */
internal val HTTP_TAB: ConfigTab =
    ConfigTab(
        title = R.string.admin_config_tab_http,
        rows =
            listOf(
                ConfigRow(field = HttpConfigField.ProxyUrl, label = R.string.admin_config_http_proxy),
                ConfigRow(field = HttpConfigField.SendUserAgent, label = R.string.admin_config_http_send_agent),
                ConfigRow(
                    field = HttpConfigField.UserAgent,
                    label = R.string.admin_config_http_agent,
                    parent = HttpConfigField.SendUserAgent,
                ),
                ConfigRow(field = HttpConfigField.TlsVersions, label = R.string.admin_config_http_tls),
                ConfigRow(field = HttpConfigField.SecurityHeaders, label = R.string.admin_config_http_security),
                securityRow(field = HttpConfigField.Sts, label = R.string.admin_config_http_sts),
                securityRow(field = HttpConfigField.StsMaxAge, label = R.string.admin_config_http_sts_age),
                securityRow(field = HttpConfigField.CtMaxAge, label = R.string.admin_config_http_ct_age),
                securityRow(field = HttpConfigField.ReferrerPolicy, label = R.string.admin_config_http_referrer),
                securityRow(field = HttpConfigField.UnsafeEval, label = R.string.admin_config_http_unsafe_eval),
                securityRow(field = HttpConfigField.ReportUrl, label = R.string.admin_config_http_report),
                ConfigRow(field = HttpConfigField.VapidSubject, label = R.string.admin_config_http_vapid_subject),
                ConfigRow(field = HttpConfigField.VapidPublicKey, label = R.string.admin_config_http_vapid_public),
                ConfigRow(field = HttpConfigField.VapidPrivateKey, label = R.string.admin_config_http_vapid_private),
            ),
    )

/** A row listing servers, each a domain and why. */
private fun domainRow(
    field: ConfigField,
    @StringRes label: Int,
): ConfigRow = ConfigRow(field = field, label = label, labels = PairLabels.DomainReason)

/** A row of the security headers, which needs their switch on. */
private fun securityRow(
    field: HttpConfigField,
    @StringRes label: Int,
): ConfigRow = ConfigRow(field = field, label = label, parent = HttpConfigField.SecurityHeaders)
