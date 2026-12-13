package zone.thewired.droid.protocol.activitypub.admin.pleroma

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import zone.thewired.droid.core.protocol.admin.AdminAnnouncement
import zone.thewired.droid.core.protocol.admin.AdminAnnouncementDraft
import zone.thewired.droid.protocol.activitypub.mapping.parseInstantOrEpoch
import zone.thewired.droid.protocol.activitypub.mapping.parseInstantOrNull

/** Any HTML tag, to strip when the server sends no raw text. */
private val TAG = Regex("<[^>]*>")

/** This announcement in the neutral model. */
internal fun AnnouncementEntity.toAnnouncement(): AdminAnnouncement =
    AdminAnnouncement(
        id = id,
        text = pleroma.rawContent ?: content.replace(regex = TAG, replacement = ""),
        startsAt = parseInstantOrNull(startsAt),
        endsAt = parseInstantOrNull(endsAt),
        isAllDay = isAllDay,
        publishedAt = parseInstantOrEpoch(publishedAt),
    )

/** The JSON the admin API takes for this draft: every field, with `null` for a missing time. */
internal fun AdminAnnouncementDraft.toJson(): JsonObject =
    JsonObject(
        mapOf(
            "content" to JsonPrimitive(text.trim()),
            "starts_at" to (startsAt?.let { JsonPrimitive(it.toString()) } ?: JsonNull),
            "ends_at" to (endsAt?.let { JsonPrimitive(it.toString()) } ?: JsonNull),
            "all_day" to JsonPrimitive(isAllDay),
        ),
    )
