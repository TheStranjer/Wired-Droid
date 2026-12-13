package zone.thewired.droid.core.protocol.admin

/** The settings of the media proxy tab: proxying remote media, clearing its cache, and making previews. */
public enum class MediaProxyConfigField(
    override val kind: ConfigKind,
) : ConfigField {
    /** Whether media from other servers is served through this one. */
    Enabled(ConfigKind.Flag),

    /** The address proxied media is served from. */
    BaseUrl(ConfigKind.Text),

    /** Whether a failed proxy request is redirected to the original. */
    RedirectOnFailure(ConfigKind.Flag),

    /** The hosts whose media is not proxied. */
    Whitelist(ConfigKind.TextList),

    /** Whether the proxy's cache is cleared when media is deleted. */
    Invalidation(ConfigKind.Flag),

    /** How the proxy's cache is cleared. */
    InvalidationProvider(ConfigKind.Choice),

    /** The method of the request that clears the cache. */
    HttpMethod(ConfigKind.Text),

    /** The headers of the request that clears the cache. */
    HttpHeaders(ConfigKind.PairList),

    /** The script that clears the cache. */
    ScriptPath(ConfigKind.Text),

    /** The format of the addresses the script is given. */
    UrlFormat(ConfigKind.Text),

    /** The most bytes a proxied file may have. */
    MaxBodyLength(ConfigKind.Whole),

    /** The most milliseconds reading a proxied file may take. */
    MaxReadDuration(ConfigKind.Whole),

    /** Whether smaller previews of media are made. */
    Preview(ConfigKind.Flag),

    /** The image quality of a preview. */
    PreviewQuality(ConfigKind.Whole),

    /** The fewest bytes a file needs to get a preview. */
    PreviewMinLength(ConfigKind.Whole),

    /** The widest a preview may be, in pixels. */
    PreviewMaxWidth(ConfigKind.Whole),

    /** The tallest a preview may be, in pixels. */
    PreviewMaxHeight(ConfigKind.Whole),
}
