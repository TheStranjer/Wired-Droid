package zone.thewired.droid.feature.admin.config

import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.admin.PeerCrawlConfigField
import zone.thewired.droid.feature.admin.R

/** The connected crawl tab: Wired-only, shown when the server runs the crawl. */
internal val PEER_CRAWL_TAB: ConfigTab =
    ConfigTab(
        title = R.string.admin_config_tab_crawl,
        rows =
            listOf(
                ConfigRow(field = PeerCrawlConfigField.Enabled, label = R.string.admin_config_crawl_enabled),
                ConfigRow(
                    field = PeerCrawlConfigField.HourlyBudget,
                    label = R.string.admin_config_crawl_budget,
                    parent = PeerCrawlConfigField.Enabled,
                ),
                ConfigRow(
                    field = PeerCrawlConfigField.FrontierCap,
                    label = R.string.admin_config_crawl_frontier,
                    parent = PeerCrawlConfigField.Enabled,
                ),
                ConfigRow(
                    field = PeerCrawlConfigField.TrendFetchTopN,
                    label = R.string.admin_config_crawl_trends,
                    parent = PeerCrawlConfigField.Enabled,
                ),
                ConfigRow(
                    field = PeerCrawlConfigField.RefreshHourlyBudget,
                    label = R.string.admin_config_crawl_refresh_budget,
                    parent = PeerCrawlConfigField.Enabled,
                ),
                ConfigRow(
                    field = PeerCrawlConfigField.RefreshSampleRatio,
                    label = R.string.admin_config_crawl_refresh_ratio,
                    parent = PeerCrawlConfigField.Enabled,
                ),
            ),
        capability = Capability.AdminPeerCrawl,
    )
