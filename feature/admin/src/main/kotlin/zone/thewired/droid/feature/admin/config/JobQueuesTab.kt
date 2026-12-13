package zone.thewired.droid.feature.admin.config

import zone.thewired.droid.core.protocol.admin.JobQueueConfigField
import zone.thewired.droid.feature.admin.R

/** The job queues tab: the connection pools, their sizes, waiting requests and timeouts. */
internal val JOB_QUEUES_TAB: ConfigTab =
    ConfigTab(
        title = R.string.admin_config_tab_job_queues,
        rows =
            listOf(
                ConfigRow(
                    field = JobQueueConfigField.ConnectTimeout,
                    label = R.string.admin_config_jobs_connect_timeout,
                ),
                ConfigRow(
                    field = JobQueueConfigField.AcquisitionRetries,
                    label = R.string.admin_config_jobs_acquisition_retries,
                ),
                ConfigRow(
                    field = JobQueueConfigField.AcquisitionWait,
                    label = R.string.admin_config_jobs_acquisition_wait,
                ),
                ConfigRow(field = JobQueueConfigField.Retry, label = R.string.admin_config_jobs_retry),
                ConfigRow(
                    field = JobQueueConfigField.MaxConnections,
                    label = R.string.admin_config_jobs_max_connections,
                ),
                ConfigRow(field = JobQueueConfigField.MaxIdleTime, label = R.string.admin_config_jobs_max_idle),
                ConfigRow(field = JobQueueConfigField.ReclaimMultiplier, label = R.string.admin_config_jobs_reclaim),
                ConfigRow(field = JobQueueConfigField.DefaultSize, label = R.string.admin_config_jobs_default_size),
                ConfigRow(
                    field = JobQueueConfigField.DefaultMaxWaiting,
                    label = R.string.admin_config_jobs_default_waiting,
                ),
                ConfigRow(
                    field = JobQueueConfigField.DefaultRecvTimeout,
                    label = R.string.admin_config_jobs_default_timeout,
                ),
                ConfigRow(
                    field = JobQueueConfigField.FederationSize,
                    label = R.string.admin_config_jobs_federation_size,
                ),
                ConfigRow(
                    field = JobQueueConfigField.FederationMaxWaiting,
                    label = R.string.admin_config_jobs_federation_waiting,
                ),
                ConfigRow(
                    field = JobQueueConfigField.FederationRecvTimeout,
                    label = R.string.admin_config_jobs_federation_timeout,
                ),
                ConfigRow(
                    field = JobQueueConfigField.RichMediaSize,
                    label = R.string.admin_config_jobs_rich_media_size,
                ),
                ConfigRow(
                    field = JobQueueConfigField.RichMediaMaxWaiting,
                    label = R.string.admin_config_jobs_rich_media_waiting,
                ),
                ConfigRow(
                    field = JobQueueConfigField.RichMediaRecvTimeout,
                    label = R.string.admin_config_jobs_rich_media_timeout,
                ),
                ConfigRow(field = JobQueueConfigField.MediaSize, label = R.string.admin_config_jobs_media_size),
                ConfigRow(
                    field = JobQueueConfigField.MediaMaxWaiting,
                    label = R.string.admin_config_jobs_media_waiting,
                ),
                ConfigRow(
                    field = JobQueueConfigField.MediaRecvTimeout,
                    label = R.string.admin_config_jobs_media_timeout,
                ),
                ConfigRow(
                    field = JobQueueConfigField.HackneyFederationConnections,
                    label = R.string.admin_config_jobs_hackney_federation_connections,
                ),
                ConfigRow(
                    field = JobQueueConfigField.HackneyFederationTimeout,
                    label = R.string.admin_config_jobs_hackney_federation_timeout,
                ),
                ConfigRow(
                    field = JobQueueConfigField.HackneyMediaConnections,
                    label = R.string.admin_config_jobs_hackney_media_connections,
                ),
                ConfigRow(
                    field = JobQueueConfigField.HackneyMediaTimeout,
                    label = R.string.admin_config_jobs_hackney_media_timeout,
                ),
                ConfigRow(
                    field = JobQueueConfigField.HackneyRichMediaConnections,
                    label = R.string.admin_config_jobs_hackney_rich_media_connections,
                ),
                ConfigRow(
                    field = JobQueueConfigField.HackneyRichMediaTimeout,
                    label = R.string.admin_config_jobs_hackney_rich_media_timeout,
                ),
                ConfigRow(
                    field = JobQueueConfigField.HackneyUploadConnections,
                    label = R.string.admin_config_jobs_hackney_upload_connections,
                ),
                ConfigRow(
                    field = JobQueueConfigField.HackneyUploadTimeout,
                    label = R.string.admin_config_jobs_hackney_upload_timeout,
                ),
            ),
    )
