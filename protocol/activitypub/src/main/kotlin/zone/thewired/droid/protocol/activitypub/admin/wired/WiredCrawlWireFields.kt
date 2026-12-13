package zone.thewired.droid.protocol.activitypub.admin.wired

import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.PeerCrawlConfigField
import zone.thewired.droid.protocol.activitypub.admin.pleroma.WireField

/** Where WiredBE keeps the crawl settings. */
internal val WIRED_CRAWL_WIRE_FIELDS: Map<ConfigField, WireField> =
    mapOf(
        PeerCrawlConfigField.Enabled to crawl(name = "enabled"),
        PeerCrawlConfigField.HourlyBudget to crawl(name = "hourly_budget"),
        PeerCrawlConfigField.FrontierCap to crawl(name = "frontier_cap"),
        PeerCrawlConfigField.TrendFetchTopN to crawl(name = "trend_fetch_top_n"),
        PeerCrawlConfigField.RefreshHourlyBudget to crawl(name = "refresh_hourly_budget"),
        PeerCrawlConfigField.RefreshSampleRatio to crawl(name = "refresh_sample_ratio"),
    )

/** The crawl setting [name], under `:wired` / `:peer_crawl`. */
private fun crawl(name: String): WireField = WireField(group = ":wired", key = ":peer_crawl", path = listOf(name))
