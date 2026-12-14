package zone.thewired.droid.feature.admin.config

/** Every config tab, in PleromaFE's order with Wired's own last; each tab ticket adds its own. */
internal val CONFIG_TABS: List<ConfigTab> =
    listOf(
        INSTANCE_TAB,
        REGISTRATIONS_TAB,
        AUTH_TAB,
        LIMITS_TAB,
        RATES_TAB,
        POSTS_TAB,
        LINKS_TAB,
        UPLOADS_TAB,
        MEDIA_PROXY_TAB,
        FEDERATION_TAB,
        MRF_TAB,
        HTTP_TAB,
        MAILER_TAB,
        JOB_QUEUES_TAB,
        MONITORING_TAB,
        OTHER_TAB,
        CONNECTED_TAB,
        PEER_CRAWL_TAB,
    )
