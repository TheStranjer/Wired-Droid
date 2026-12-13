package zone.thewired.droid.protocol.activitypub.admin.pleroma

import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.protocol.admin.LinkConfigField
import zone.thewired.droid.core.protocol.admin.MediaProxyConfigField
import zone.thewired.droid.core.protocol.admin.PostConfigField
import zone.thewired.droid.core.protocol.admin.UploadConfigField

/** The subkey of a switch. */
private const val ENABLED = "enabled"

/** The media proxy's request settings. */
private const val PROXY_OPTS = "proxy_opts"

/** The media proxy's cache clearing settings. */
private const val INVALIDATION = "invalidation"

/** The places uploads can go, by option name. */
private val UPLOADER_OPTIONS: Map<String, ConfigValue> =
    mapOf(
        "local" to atom(name = "Pleroma.Uploaders.Local"),
        "s3" to atom(name = "Pleroma.Uploaders.S3"),
        "ipfs" to atom(name = "Pleroma.Uploaders.IPFS"),
    )

/** The ways the proxy's cache can be cleared, by option name. */
private val INVALIDATION_OPTIONS: Map<String, ConfigValue> =
    mapOf(
        "http" to atom(name = "Pleroma.Web.MediaProxy.Invalidation.Http"),
        "script" to atom(name = "Pleroma.Web.MediaProxy.Invalidation.Script"),
    )

/** Where the posts tab's settings live. */
private val POST_TAB_FIELDS: Map<ConfigField, WireField> =
    mapOf(
        PostConfigField.InstanceFavicons to dialect(key = ":instances_favicons", path = listOf(ENABLED)),
        PostConfigField.PostFormats to instance(name = "allowed_post_formats"),
        PostConfigField.RemotePostRetention to instance(name = "remote_post_retention_days"),
        PostConfigField.SkipThreadContainment to instance(name = "skip_thread_containment"),
    )

/** Where the link previews tab's settings live. */
private val LINK_TAB_FIELDS: Map<ConfigField, WireField> =
    mapOf(
        LinkConfigField.RichMedia to richMedia(name = ENABLED),
        LinkConfigField.Parsers to richMedia(name = "parsers"),
        LinkConfigField.Timeout to richMedia(name = "timeout"),
        LinkConfigField.TtlSetters to richMedia(name = "ttl_setters"),
        LinkConfigField.IgnoredTlds to richMedia(name = "ignore_tld"),
        LinkConfigField.IgnoredHosts to richMedia(name = "ignore_hosts"),
    )

/** Where the uploads tab's settings live. */
private val UPLOAD_TAB_FIELDS: Map<ConfigField, WireField> =
    mapOf(
        UploadConfigField.Uploader to
            dialect(key = "Pleroma.Upload", path = listOf("uploader"), options = UPLOADER_OPTIONS),
        UploadConfigField.LocalFolder to dialect(key = "Pleroma.Uploaders.Local", path = listOf("uploads")),
        UploadConfigField.IpfsGetGateway to ipfs(name = "get_gateway_url"),
        UploadConfigField.IpfsPostGateway to ipfs(name = "post_gateway_url"),
        UploadConfigField.S3Bucket to s3Storage(name = "bucket"),
        UploadConfigField.S3Namespace to s3Storage(name = "bucket_namespace"),
        UploadConfigField.S3Streaming to s3Storage(name = "streaming_enabled"),
        UploadConfigField.S3TruncatedNamespace to s3Storage(name = "truncated_namespace"),
        UploadConfigField.Timeout to dialect(key = "Pleroma.Uploaders.Uploader", path = listOf("timeout")),
        UploadConfigField.AttachmentLinks to instance(name = "attachment_links"),
        UploadConfigField.CleanupAttachments to instance(name = "cleanup_attachments"),
        UploadConfigField.LinkName to upload(name = "link_name"),
        UploadConfigField.FilenameLength to upload(name = "filename_display_max_length"),
        UploadConfigField.DefaultDescription to upload(name = "default_description"),
        UploadConfigField.BaseUrl to upload(name = "base_url"),
    )

/** Where the media proxy tab's settings live. */
private val PROXY_TAB_FIELDS: Map<ConfigField, WireField> =
    mapOf(
        MediaProxyConfigField.Enabled to proxy(path = listOf(ENABLED)),
        MediaProxyConfigField.BaseUrl to proxy(path = listOf("base_url")),
        MediaProxyConfigField.RedirectOnFailure to proxy(path = listOf(PROXY_OPTS, "redirect_on_failure")),
        MediaProxyConfigField.Whitelist to proxy(path = listOf("whitelist")),
        MediaProxyConfigField.Invalidation to proxy(path = listOf(INVALIDATION, ENABLED)),
        MediaProxyConfigField.InvalidationProvider to
            dialect(key = ":media_proxy", path = listOf(INVALIDATION, "provider"), options = INVALIDATION_OPTIONS),
        MediaProxyConfigField.HttpMethod to purgeRequest(name = "method"),
        MediaProxyConfigField.HttpHeaders to purgeRequest(name = "headers"),
        MediaProxyConfigField.ScriptPath to purgeScript(name = "script_path"),
        MediaProxyConfigField.UrlFormat to purgeScript(name = "url_format"),
        MediaProxyConfigField.MaxBodyLength to proxy(path = listOf(PROXY_OPTS, "max_body_length")),
        MediaProxyConfigField.MaxReadDuration to proxy(path = listOf(PROXY_OPTS, "max_read_duration")),
        MediaProxyConfigField.Preview to preview(name = ENABLED),
        MediaProxyConfigField.PreviewQuality to preview(name = "image_quality"),
        MediaProxyConfigField.PreviewMinLength to preview(name = "min_content_length"),
        MediaProxyConfigField.PreviewMaxWidth to preview(name = "thumbnail_max_width"),
        MediaProxyConfigField.PreviewMaxHeight to preview(name = "thumbnail_max_height"),
    )

/** Where the dialect keeps the settings of the posts, link previews, uploads and media proxy tabs. */
internal val MEDIA_WIRE_FIELDS: Map<ConfigField, WireField> =
    POST_TAB_FIELDS + LINK_TAB_FIELDS + UPLOAD_TAB_FIELDS + PROXY_TAB_FIELDS

/** The instance setting [name]. */
private fun instance(name: String): WireField = dialect(key = ":instance", path = listOf(name))

/** The link preview setting [name]. */
private fun richMedia(name: String): WireField = dialect(key = ":rich_media", path = listOf(name))

/** The upload setting [name]. */
private fun upload(name: String): WireField = dialect(key = "Pleroma.Upload", path = listOf(name))

/** The IPFS storage setting [name]. */
private fun ipfs(name: String): WireField = dialect(key = "Pleroma.Uploaders.IPFS", path = listOf(name))

/** The S3 storage setting [name]. */
private fun s3Storage(name: String): WireField = dialect(key = "Pleroma.Uploaders.S3", path = listOf(name))

/** The media proxy setting at [path]. */
private fun proxy(path: List<String>): WireField = dialect(key = ":media_proxy", path = path)

/** The setting [name] of clearing the cache with a request. */
private fun purgeRequest(name: String): WireField =
    dialect(key = "Pleroma.Web.MediaProxy.Invalidation.Http", path = listOf(name))

/** The setting [name] of clearing the cache with a script. */
private fun purgeScript(name: String): WireField =
    dialect(key = "Pleroma.Web.MediaProxy.Invalidation.Script", path = listOf(name))

/** The media preview setting [name]. */
private fun preview(name: String): WireField = dialect(key = ":media_preview_proxy", path = listOf(name))
