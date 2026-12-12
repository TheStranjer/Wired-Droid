package zone.thewired.droid.protocol.activitypub.admin.pleroma

import zone.thewired.droid.core.protocol.admin.AdminReport
import zone.thewired.droid.core.protocol.admin.AdminReportNote
import zone.thewired.droid.core.protocol.admin.AdminReportState
import zone.thewired.droid.protocol.activitypub.mapping.parseInstantOrEpoch
import zone.thewired.droid.protocol.activitypub.mapping.toPost

/** The state of a report as Pleroma names it. */
internal fun AdminReportState.pleromaName(): String =
    when (this) {
        AdminReportState.Open -> "open"
        AdminReportState.Resolved -> "resolved"
        AdminReportState.Closed -> "closed"
    }

/** This report as staff see it; [localHost] completes local handles. */
internal fun PleromaReportEntity.toAdminReport(localHost: String): AdminReport =
    AdminReport(
        id = id,
        state = AdminReportState.entries.firstOrNull { it.pleromaName() == state } ?: AdminReportState.Open,
        target = account.toAdminUser(localHost),
        reporter = actor.toAdminUser(localHost),
        comment = content.orEmpty(),
        createdAt = parseInstantOrEpoch(createdAt),
        posts = statuses.map { it.toPost(localHost) },
        notes = notes.map { it.toAdminReportNote() },
        assignee = assignedAccount?.toAdminUser(localHost),
        // Not every supported release assigns reports.
        isAssignable = false,
        hasNoteSupport = true,
    )

/** This note as staff see it. */
private fun PleromaReportNoteEntity.toAdminReportNote(): AdminReportNote =
    AdminReportNote(
        id = id,
        content = content,
        createdAt = parseInstantOrEpoch(createdAt),
        authorNickname = user?.nickname,
    )
