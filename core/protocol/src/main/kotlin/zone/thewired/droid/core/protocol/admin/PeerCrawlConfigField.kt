package zone.thewired.droid.core.protocol.admin

/** The settings of the crawl that fills the connected feed from other servers. */
public enum class PeerCrawlConfigField(
    override val kind: ConfigKind,
) : ConfigField {
    /** Whether the crawl runs. */
    Enabled(ConfigKind.Flag),

    /** Fetches the crawl may make each hour. */
    HourlyBudget(ConfigKind.Whole),

    /** How many servers may wait to be crawled. */
    FrontierCap(ConfigKind.Whole),

    /** Trending posts pulled from each server. */
    TrendFetchTopN(ConfigKind.Whole),

    /** Re-fetches of known posts each hour. */
    RefreshHourlyBudget(ConfigKind.Whole),

    /** The share of known posts re-fetched each round. */
    RefreshSampleRatio(ConfigKind.Decimal),
}
