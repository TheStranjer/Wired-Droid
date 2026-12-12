package zone.thewired.droid.protocol.activitypub.admin.pleroma

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import zone.thewired.droid.protocol.activitypub.api.entity.StatusEntity

/** A report as the Pleroma-dialect admin API sends it. */
@Serializable
internal data class PleromaReportEntity(
    /** The server's id for the report. */
    val id: String,
    /** Where the report stands: `open`, `resolved` or `closed`. */
    val state: String = "open",
    /** The reported account. */
    val account: PleromaAdminAccountEntity,
    /** The account that filed the report. */
    val actor: PleromaAdminAccountEntity,
    /** What the reporter wrote. */
    val content: String? = null,
    /** When the report was filed (ISO 8601). */
    @SerialName("created_at") val createdAt: String? = null,
    /** The reported statuses. */
    val statuses: List<StatusEntity> = emptyList(),
    /** The moderators' notes. */
    val notes: List<PleromaReportNoteEntity> = emptyList(),
    /** The moderator handling the report, or null. */
    @SerialName("assigned_account") val assignedAccount: PleromaAdminAccountEntity? = null,
)

/** A moderator's note on a report. */
@Serializable
internal data class PleromaReportNoteEntity(
    /** The server's id for the note. */
    val id: String,
    /** What the note says. */
    val content: String = "",
    /** When the note was written (ISO 8601). */
    @SerialName("created_at") val createdAt: String? = null,
    /** Who wrote it, when the server says. */
    val user: PleromaAdminAccountEntity? = null,
)

/** One page of reports: those on it and how many there are in all. */
@Serializable
internal data class PleromaReportPageEntity(
    /** How many reports match, over all pages. */
    val total: Long = 0,
    /** The reports on this page. */
    val reports: List<PleromaReportEntity> = emptyList(),
)
