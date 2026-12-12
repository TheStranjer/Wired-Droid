package zone.thewired.droid.protocol.activitypub.admin.mastodon

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import zone.thewired.droid.core.protocol.admin.AdminReport
import zone.thewired.droid.core.protocol.admin.AdminReportState
import zone.thewired.droid.protocol.activitypub.api.entity.StatusEntity
import zone.thewired.droid.protocol.activitypub.mapping.parseInstantOrEpoch
import zone.thewired.droid.protocol.activitypub.mapping.toPost

/** A report as Mastodon's admin API sends it. */
@Serializable
internal data class MastodonReportEntity(
    /** The server's identifier for the report. */
    val id: String,
    /** Whether a moderator has resolved it. */
    @SerialName("action_taken") val isActionTaken: Boolean = false,
    /** What the reporter wrote. */
    val comment: String = "",
    /** When it was filed (ISO 8601). */
    @SerialName("created_at") val createdAt: String? = null,
    /** Who filed it. */
    val account: MastodonAdminAccountEntity,
    /** Who it is about. */
    @SerialName("target_account") val targetAccount: MastodonAdminAccountEntity,
    /** The moderator who took it, or null. */
    @SerialName("assigned_account") val assignedAccount: MastodonAdminAccountEntity? = null,
    /** The reported statuses. */
    val statuses: List<StatusEntity> = emptyList(),
)

/** This report as staff see it: resolved once acted on, assignable, and without notes, which Mastodon lacks. */
internal fun MastodonReportEntity.toAdminReport(localHost: String): AdminReport =
    AdminReport(
        id = id,
        state = if (isActionTaken) AdminReportState.Resolved else AdminReportState.Open,
        target = targetAccount.toAdminUser(localHost),
        reporter = account.toAdminUser(localHost),
        comment = comment,
        createdAt = parseInstantOrEpoch(createdAt),
        posts = statuses.map { it.toPost(localHost) },
        notes = emptyList(),
        assignee = assignedAccount?.toAdminUser(localHost),
        isAssignable = true,
        hasNoteSupport = false,
    )
