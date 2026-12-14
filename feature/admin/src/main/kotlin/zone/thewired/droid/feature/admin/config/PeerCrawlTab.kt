package zone.thewired.droid.feature.admin.config

import androidx.annotation.StringRes
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.admin.ConnectedConfigField
import zone.thewired.droid.core.protocol.admin.PeerCrawlConfigField
import zone.thewired.droid.feature.admin.R

/** The Connected mode's option under which the server crawls. */
private const val CRAWL_MODE = "crawl"

/** The connected crawl tab: Wired-only, its budgets editable while the Connected mode is crawl. */
internal val PEER_CRAWL_TAB: ConfigTab =
    ConfigTab(
        title = R.string.admin_config_tab_crawl,
        rows =
            listOf(
                crawlRow(field = PeerCrawlConfigField.HourlyBudget, label = R.string.admin_config_crawl_budget),
                crawlRow(field = PeerCrawlConfigField.FrontierCap, label = R.string.admin_config_crawl_frontier),
                crawlRow(field = PeerCrawlConfigField.TrendFetchTopN, label = R.string.admin_config_crawl_trends),
                crawlRow(
                    field = PeerCrawlConfigField.RefreshHourlyBudget,
                    label = R.string.admin_config_crawl_refresh_budget,
                ),
                crawlRow(
                    field = PeerCrawlConfigField.RefreshSampleRatio,
                    label = R.string.admin_config_crawl_refresh_ratio,
                ),
            ),
        capability = Capability.AdminConnected,
    )

/** The row of the crawl budget [field], named by [label], which needs the crawl mode. */
private fun crawlRow(
    field: PeerCrawlConfigField,
    @StringRes label: Int,
): ConfigRow =
    ConfigRow(
        field = field,
        label = label,
        parent = ConnectedConfigField.Mode,
        parentChoice = CRAWL_MODE,
    )
