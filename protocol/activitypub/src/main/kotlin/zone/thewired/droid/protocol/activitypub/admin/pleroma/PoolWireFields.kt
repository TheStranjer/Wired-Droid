package zone.thewired.droid.protocol.activitypub.admin.pleroma

import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.JobQueueConfigField

/** The settings of the shared connection pool. */
private val CONNECTION_FIELDS: Map<ConfigField, WireField> =
    mapOf(
        JobQueueConfigField.ConnectTimeout to connections(name = "connect_timeout"),
        JobQueueConfigField.AcquisitionRetries to connections(name = "connection_acquisition_retries"),
        JobQueueConfigField.AcquisitionWait to connections(name = "connection_acquisition_wait"),
        JobQueueConfigField.Retry to connections(name = "retry"),
        JobQueueConfigField.MaxConnections to connections(name = "max_connections"),
        JobQueueConfigField.MaxIdleTime to connections(name = "max_idle_time"),
        JobQueueConfigField.ReclaimMultiplier to connections(name = "reclaim_multiplier"),
    )

/** The subkeys of a request pool, in the order [REQUEST_POOLS] lists their fields. */
private val REQUEST_POOL_SUBKEYS: List<String> = listOf("size", "max_waiting", "recv_timeout")

/** The request pools, each with the fields of its size, waiting requests and answer timeout. */
private val REQUEST_POOLS: Map<String, List<JobQueueConfigField>> =
    mapOf(
        "default" to
            listOf(
                JobQueueConfigField.DefaultSize,
                JobQueueConfigField.DefaultMaxWaiting,
                JobQueueConfigField.DefaultRecvTimeout,
            ),
        "federation" to
            listOf(
                JobQueueConfigField.FederationSize,
                JobQueueConfigField.FederationMaxWaiting,
                JobQueueConfigField.FederationRecvTimeout,
            ),
        "rich_media" to
            listOf(
                JobQueueConfigField.RichMediaSize,
                JobQueueConfigField.RichMediaMaxWaiting,
                JobQueueConfigField.RichMediaRecvTimeout,
            ),
        "media" to
            listOf(
                JobQueueConfigField.MediaSize,
                JobQueueConfigField.MediaMaxWaiting,
                JobQueueConfigField.MediaRecvTimeout,
            ),
    )

/** The subkeys of a hackney pool, in the order [HACKNEY_POOLS] lists their fields. */
private val HACKNEY_POOL_SUBKEYS: List<String> = listOf("max_connections", "timeout")

/** The hackney pools, each with the fields of its connections and timeout. */
private val HACKNEY_POOLS: Map<String, List<JobQueueConfigField>> =
    mapOf(
        "federation" to
            listOf(
                JobQueueConfigField.HackneyFederationConnections,
                JobQueueConfigField.HackneyFederationTimeout,
            ),
        "media" to
            listOf(
                JobQueueConfigField.HackneyMediaConnections,
                JobQueueConfigField.HackneyMediaTimeout,
            ),
        "rich_media" to
            listOf(
                JobQueueConfigField.HackneyRichMediaConnections,
                JobQueueConfigField.HackneyRichMediaTimeout,
            ),
        "upload" to
            listOf(
                JobQueueConfigField.HackneyUploadConnections,
                JobQueueConfigField.HackneyUploadTimeout,
            ),
    )

/** Where the settings of each request pool live. */
private val REQUEST_POOL_FIELDS: Map<ConfigField, WireField> =
    buildMap {
        REQUEST_POOLS.forEach { (poolName, fields) ->
            putAll(fields.zip(REQUEST_POOL_SUBKEYS.map { pool(pool = poolName, name = it) }))
        }
    }

/** Where the settings of each hackney pool live. */
private val HACKNEY_POOL_FIELDS: Map<ConfigField, WireField> =
    buildMap {
        HACKNEY_POOLS.forEach { (poolName, fields) ->
            putAll(fields.zip(HACKNEY_POOL_SUBKEYS.map { hackney(pool = poolName, name = it) }))
        }
    }

/** Where the dialect keeps the settings of the job queues tab. */
internal val POOL_WIRE_FIELDS: Map<ConfigField, WireField> =
    CONNECTION_FIELDS + REQUEST_POOL_FIELDS + HACKNEY_POOL_FIELDS

/** The setting [name] of the request pool [pool]. */
private fun pool(
    pool: String,
    name: String,
): WireField = dialect(key = ":pools", path = listOf(pool, name))

/** The setting [name] of the hackney pool [pool]. */
private fun hackney(
    pool: String,
    name: String,
): WireField = dialect(key = ":hackney_pools", path = listOf(pool, name))

/** The setting [name] of the shared connection pool. */
private fun connections(name: String): WireField = dialect(key = ":connections_pool", path = listOf(name))
