package zone.thewired.droid.feature.admin.config

import androidx.annotation.StringRes
import zone.thewired.droid.core.protocol.admin.LinkConfigField
import zone.thewired.droid.core.protocol.admin.MediaProxyConfigField
import zone.thewired.droid.core.protocol.admin.PostConfigField
import zone.thewired.droid.core.protocol.admin.UploadConfigField
import zone.thewired.droid.feature.admin.R

/** The posts tab. */
internal val POSTS_TAB: ConfigTab =
    ConfigTab(
        title = R.string.admin_config_tab_posts,
        rows =
            listOf(
                ConfigRow(field = PostConfigField.InstanceFavicons, label = R.string.admin_config_posts_favicons),
                ConfigRow(field = PostConfigField.PostFormats, label = R.string.admin_config_posts_formats),
                ConfigRow(field = PostConfigField.RemotePostRetention, label = R.string.admin_config_posts_retention),
                ConfigRow(
                    field = PostConfigField.SkipThreadContainment,
                    label = R.string.admin_config_posts_thread_containment,
                ),
            ),
    )

/** The link previews tab. */
internal val LINKS_TAB: ConfigTab =
    ConfigTab(
        title = R.string.admin_config_tab_links,
        rows =
            listOf(
                ConfigRow(field = LinkConfigField.RichMedia, label = R.string.admin_config_links_enabled),
                previewFetchRow(field = LinkConfigField.Parsers, label = R.string.admin_config_links_parsers),
                previewFetchRow(field = LinkConfigField.Timeout, label = R.string.admin_config_links_timeout),
                previewFetchRow(field = LinkConfigField.TtlSetters, label = R.string.admin_config_links_ttl),
                previewFetchRow(field = LinkConfigField.IgnoredTlds, label = R.string.admin_config_links_ignored_tlds),
                previewFetchRow(
                    field = LinkConfigField.IgnoredHosts,
                    label = R.string.admin_config_links_ignored_hosts,
                ),
            ),
    )

/** The uploads tab. */
internal val UPLOADS_TAB: ConfigTab =
    ConfigTab(
        title = R.string.admin_config_tab_uploads,
        rows =
            listOf(
                ConfigRow(field = UploadConfigField.Uploader, label = R.string.admin_config_uploads_uploader),
                ConfigRow(field = UploadConfigField.LocalFolder, label = R.string.admin_config_uploads_local_folder),
                ConfigRow(field = UploadConfigField.IpfsGetGateway, label = R.string.admin_config_uploads_ipfs_get),
                ConfigRow(field = UploadConfigField.IpfsPostGateway, label = R.string.admin_config_uploads_ipfs_post),
                ConfigRow(field = UploadConfigField.S3Bucket, label = R.string.admin_config_uploads_s3_bucket),
                ConfigRow(field = UploadConfigField.S3Namespace, label = R.string.admin_config_uploads_s3_namespace),
                ConfigRow(field = UploadConfigField.S3Streaming, label = R.string.admin_config_uploads_s3_streaming),
                ConfigRow(
                    field = UploadConfigField.S3TruncatedNamespace,
                    label = R.string.admin_config_uploads_s3_truncated,
                ),
                ConfigRow(field = UploadConfigField.Timeout, label = R.string.admin_config_uploads_timeout),
                ConfigRow(
                    field = UploadConfigField.AttachmentLinks,
                    label = R.string.admin_config_uploads_attachment_links,
                ),
                ConfigRow(field = UploadConfigField.CleanupAttachments, label = R.string.admin_config_uploads_cleanup),
                ConfigRow(field = UploadConfigField.LinkName, label = R.string.admin_config_uploads_link_name),
                ConfigRow(
                    field = UploadConfigField.FilenameLength,
                    label = R.string.admin_config_uploads_filename_length,
                ),
                ConfigRow(
                    field = UploadConfigField.DefaultDescription,
                    label = R.string.admin_config_uploads_default_description,
                ),
                ConfigRow(field = UploadConfigField.BaseUrl, label = R.string.admin_config_uploads_base_url),
            ),
    )

/** The media proxy tab. */
internal val MEDIA_PROXY_TAB: ConfigTab =
    ConfigTab(
        title = R.string.admin_config_tab_media_proxy,
        rows =
            listOf(
                ConfigRow(field = MediaProxyConfigField.Enabled, label = R.string.admin_config_proxy_enabled),
                ConfigRow(field = MediaProxyConfigField.BaseUrl, label = R.string.admin_config_proxy_base_url),
                ConfigRow(
                    field = MediaProxyConfigField.RedirectOnFailure,
                    label = R.string.admin_config_proxy_redirect,
                ),
                ConfigRow(field = MediaProxyConfigField.Whitelist, label = R.string.admin_config_proxy_whitelist),
                ConfigRow(field = MediaProxyConfigField.Invalidation, label = R.string.admin_config_proxy_invalidation),
                invalidationRow(
                    field = MediaProxyConfigField.InvalidationProvider,
                    label = R.string.admin_config_proxy_invalidation_provider,
                ),
                invalidationRow(
                    field = MediaProxyConfigField.HttpMethod,
                    label = R.string.admin_config_proxy_http_method,
                ),
                invalidationRow(
                    field = MediaProxyConfigField.HttpHeaders,
                    label = R.string.admin_config_proxy_http_headers,
                ),
                invalidationRow(
                    field = MediaProxyConfigField.ScriptPath,
                    label = R.string.admin_config_proxy_script_path,
                ),
                invalidationRow(
                    field = MediaProxyConfigField.UrlFormat,
                    label = R.string.admin_config_proxy_url_format,
                ),
                ConfigRow(field = MediaProxyConfigField.MaxBodyLength, label = R.string.admin_config_proxy_max_body),
                ConfigRow(field = MediaProxyConfigField.MaxReadDuration, label = R.string.admin_config_proxy_max_read),
                ConfigRow(field = MediaProxyConfigField.Preview, label = R.string.admin_config_proxy_preview),
                previewRow(
                    field = MediaProxyConfigField.PreviewQuality,
                    label = R.string.admin_config_proxy_preview_quality,
                ),
                previewRow(
                    field = MediaProxyConfigField.PreviewMinLength,
                    label = R.string.admin_config_proxy_preview_min_length,
                ),
                previewRow(
                    field = MediaProxyConfigField.PreviewMaxWidth,
                    label = R.string.admin_config_proxy_preview_width,
                ),
                previewRow(
                    field = MediaProxyConfigField.PreviewMaxHeight,
                    label = R.string.admin_config_proxy_preview_height,
                ),
            ),
    )

/** A row of fetching link previews, which needs its switch on. */
private fun previewFetchRow(
    field: LinkConfigField,
    @StringRes label: Int,
): ConfigRow = ConfigRow(field = field, label = label, parent = LinkConfigField.RichMedia)

/** A row of clearing the proxy's cache, which needs its switch on. */
private fun invalidationRow(
    field: MediaProxyConfigField,
    @StringRes label: Int,
): ConfigRow = ConfigRow(field = field, label = label, parent = MediaProxyConfigField.Invalidation)

/** A row of media previews, which needs their switch on. */
private fun previewRow(
    field: MediaProxyConfigField,
    @StringRes label: Int,
): ConfigRow = ConfigRow(field = field, label = label, parent = MediaProxyConfigField.Preview)
