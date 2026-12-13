package zone.thewired.droid.protocol.activitypub.admin.pleroma

import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.protocol.admin.FederationConfigField
import zone.thewired.droid.core.protocol.admin.HttpConfigField
import zone.thewired.droid.core.protocol.admin.MrfConfigField

/** The config group of the web push keys, which is not the dialect's main one. */
private const val WEB_PUSH_GROUP = ":web_push_encryption"

/** The name of rejecting: an action on old posts, and the list of several policies. */
private const val REJECT = "reject"

/** The list of what several policies keep off the federated timeline. */
private const val TIMELINE_REMOVAL = "federated_timeline_removal"

/** The message rewrite policies, by option name. */
private val POLICY_OPTIONS: Map<String, ConfigValue> =
    mapOf(
        "simple" to policy(name = "SimplePolicy"),
        "keyword" to policy(name = "KeywordPolicy"),
        "hellthread" to policy(name = "HellthreadPolicy"),
        "object_age" to policy(name = "ObjectAgePolicy"),
        "hashtag" to policy(name = "HashtagPolicy"),
        "tag" to policy(name = "TagPolicy"),
        "anti_link_spam" to policy(name = "AntiLinkSpamPolicy"),
        "noop" to policy(name = "NoOpPolicy"),
        "normalize_markup" to policy(name = "NormalizeMarkup"),
    )

/** What can happen to an old post, by option name. */
private val AGE_ACTION_OPTIONS: Map<String, ConfigValue> =
    mapOf(
        "delist" to atom(name = ":delist"),
        "strip_followers" to atom(name = ":strip_followers"),
        REJECT to atom(name = ":reject"),
    )

/** The TLS versions, by option name. */
private val TLS_OPTIONS: Map<String, ConfigValue> =
    mapOf(
        "tlsv1.3" to atom(name = ":tlsv1.3"),
        "tlsv1.2" to atom(name = ":tlsv1.2"),
        "tlsv1.1" to atom(name = ":tlsv1.1"),
        "tlsv1" to atom(name = ":tlsv1"),
    )

/** Where the federation tab's settings live. */
private val FEDERATION_TAB_FIELDS: Map<ConfigField, WireField> =
    mapOf(
        FederationConfigField.Federating to instance(name = "federating"),
        FederationConfigField.ExternalUserSync to instance(name = "external_user_synchronization"),
        FederationConfigField.QuarantinedInstances to instance(name = "quarantined_instances"),
        FederationConfigField.RejectedInstances to instance(name = "rejected_instances"),
        FederationConfigField.UnfollowBlocked to activitypub(name = "unfollow_blocked"),
        FederationConfigField.OutgoingBlocks to activitypub(name = "outgoing_blocks"),
        FederationConfigField.BlockersVisible to activitypub(name = "blockers_visible"),
        FederationConfigField.FollowHandshakeTimeout to activitypub(name = "follow_handshake_timeout"),
        FederationConfigField.NoteRepliesLimit to activitypub(name = "note_replies_output_limit"),
        FederationConfigField.IncomingRepliesDepth to instance(name = "federation_incoming_replies_max_depth"),
        FederationConfigField.ReachabilityTimeout to instance(name = "federation_reachability_timeout_days"),
        FederationConfigField.AllowRelay to instance(name = "allow_relay"),
        FederationConfigField.SignedFetches to activitypub(name = "sign_object_fetches"),
        FederationConfigField.AuthorizedFetch to activitypub(name = "authorized_fetch_mode"),
        FederationConfigField.ClientApi to activitypub(name = "client_api_enabled"),
    )

/** Where the MRF tab's settings live. */
private val MRF_TAB_FIELDS: Map<ConfigField, WireField> =
    mapOf(
        MrfConfigField.Policies to dialect(key = ":mrf", path = listOf("policies"), options = POLICY_OPTIONS),
        MrfConfigField.Transparency to dialect(key = ":mrf", path = listOf("transparency")),
        MrfConfigField.Accept to simple(name = "accept"),
        MrfConfigField.Reject to simple(name = REJECT),
        MrfConfigField.RejectDeletes to simple(name = "reject_deletes"),
        MrfConfigField.MediaRemoval to simple(name = "media_removal"),
        MrfConfigField.MediaNsfw to simple(name = "media_nsfw"),
        MrfConfigField.AvatarRemoval to simple(name = "avatar_removal"),
        MrfConfigField.BannerRemoval to simple(name = "banner_removal"),
        MrfConfigField.BackgroundRemoval to simple(name = "background_removal"),
        MrfConfigField.ReportRemoval to simple(name = "report_removal"),
        MrfConfigField.FederatedTimelineRemoval to simple(name = TIMELINE_REMOVAL),
        MrfConfigField.FollowersOnly to simple(name = "followers_only"),
        MrfConfigField.KeywordReject to keyword(name = REJECT),
        MrfConfigField.KeywordUnlisted to keyword(name = TIMELINE_REMOVAL),
        MrfConfigField.KeywordReplace to keyword(name = "replace"),
        MrfConfigField.HellthreadDelist to hellthread(name = "delist_threshold"),
        MrfConfigField.HellthreadReject to hellthread(name = "reject_threshold"),
        MrfConfigField.AgeThreshold to dialect(key = ":mrf_object_age", path = listOf("threshold")),
        MrfConfigField.AgeActions to
            dialect(key = ":mrf_object_age", path = listOf("actions"), options = AGE_ACTION_OPTIONS),
        MrfConfigField.HashtagSensitive to hashtag(name = "sensitive"),
        MrfConfigField.HashtagReject to hashtag(name = REJECT),
        MrfConfigField.HashtagUnlisted to hashtag(name = TIMELINE_REMOVAL),
    )

/** Where the HTTP tab's settings live. */
private val HTTP_TAB_FIELDS: Map<ConfigField, WireField> =
    mapOf(
        HttpConfigField.ProxyUrl to http(path = listOf("proxy_url")),
        HttpConfigField.SendUserAgent to http(path = listOf("send_user_agent")),
        HttpConfigField.UserAgent to http(path = listOf("user_agent")),
        HttpConfigField.TlsVersions to
            dialect(key = ":http", path = listOf("adapter", "ssl_options", "versions"), options = TLS_OPTIONS),
        HttpConfigField.SecurityHeaders to security(name = "enabled"),
        HttpConfigField.Sts to security(name = "sts"),
        HttpConfigField.StsMaxAge to security(name = "sts_max_age"),
        HttpConfigField.CtMaxAge to security(name = "ct_max_age"),
        HttpConfigField.ReferrerPolicy to security(name = "referrer_policy"),
        HttpConfigField.UnsafeEval to security(name = "allow_unsafe_eval"),
        HttpConfigField.ReportUrl to security(name = "report_url"),
        HttpConfigField.VapidSubject to vapid(name = "subject"),
        HttpConfigField.VapidPublicKey to vapid(name = "public_key"),
        HttpConfigField.VapidPrivateKey to vapid(name = "private_key"),
    )

/** Where the dialect keeps the settings of the federation, MRF and HTTP tabs. */
internal val FEDERATION_WIRE_FIELDS: Map<ConfigField, WireField> =
    FEDERATION_TAB_FIELDS + MRF_TAB_FIELDS + HTTP_TAB_FIELDS

/** The message rewrite policy module [name]. */
private fun policy(name: String): ConfigValue = atom(name = "Pleroma.Web.ActivityPub.MRF.$name")

/** The instance setting [name]. */
private fun instance(name: String): WireField = dialect(key = ":instance", path = listOf(name))

/** The ActivityPub setting [name]. */
private fun activitypub(name: String): WireField = dialect(key = ":activitypub", path = listOf(name))

/** The server list [name] of the simple policy. */
private fun simple(name: String): WireField = dialect(key = ":mrf_simple", path = listOf(name))

/** The setting [name] of the keyword policy. */
private fun keyword(name: String): WireField = dialect(key = ":mrf_keyword", path = listOf(name))

/** The threshold [name] of the hellthread policy. */
private fun hellthread(name: String): WireField = dialect(key = ":mrf_hellthread", path = listOf(name))

/** The hashtag list [name] of the hashtag policy. */
private fun hashtag(name: String): WireField = dialect(key = ":mrf_hashtag", path = listOf(name))

/** The outgoing request setting at [path]. */
private fun http(path: List<String>): WireField = dialect(key = ":http", path = path)

/** The security header setting [name]. */
private fun security(name: String): WireField = dialect(key = ":http_security", path = listOf(name))

/** The web push key setting [name]. */
private fun vapid(name: String): WireField =
    WireField(group = WEB_PUSH_GROUP, key = ":vapid_details", path = listOf(name))
