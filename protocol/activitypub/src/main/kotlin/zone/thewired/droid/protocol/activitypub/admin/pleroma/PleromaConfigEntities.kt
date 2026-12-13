package zone.thewired.droid.protocol.activitypub.admin.pleroma

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull

/** The answer of `GET` and `POST /api/v1/pleroma/admin/config`. */
@Serializable
internal data class ConfigBody(
    /** The groups and keys the server holds. */
    val configs: List<ConfigEntryEntity> = emptyList(),
    /** Whether a change waits for a restart. */
    @SerialName("need_reboot") val isRebootNeeded: Boolean = false,
)

/** One group and key of a [ConfigBody]. */
@Serializable
internal data class ConfigEntryEntity(
    /** The config group. */
    val group: String,
    /** The key inside the group. */
    val key: String,
    /** The effective value, in the dialect's spelling. */
    val value: JsonElement = JsonNull,
    /** The first-level subkeys an admin stored, or the key itself for a value that is no keyword list. */
    val db: List<String> = emptyList(),
)

/** The answer of `GET /api/v1/pleroma/admin/need_reboot`. */
@Serializable
internal data class RebootEntity(
    /** Whether a change waits for a restart. */
    @SerialName("need_reboot") val isRebootNeeded: Boolean = false,
)

/** One entry of `GET /api/v1/pleroma/admin/config/descriptions`; children describe the subkeys. */
@Serializable
internal data class DescriptionEntity(
    /** The config group, on top-level entries. */
    val group: String? = null,
    /** The key or subkey described. */
    val key: String? = null,
    /** The server's help text. */
    val description: String? = null,
    /** The descriptions of the subkeys. */
    val children: List<DescriptionEntity> = emptyList(),
)
