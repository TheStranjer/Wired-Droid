package zone.thewired.droid.feature.compose

import zone.thewired.droid.core.datastore.StoredDraft
import zone.thewired.droid.core.model.Visibility
import kotlin.time.Instant

/** A kept draft under [context] holding [text], saved at [savedAt]. */
internal fun keptDraft(
    context: String,
    text: String = "kept words",
    savedAt: Instant = ComposeTestDoubles.now,
): StoredDraft =
    StoredDraft(
        context = context,
        text = text,
        spoilerText = "",
        isSpoilerShown = false,
        visibility = Visibility.Public,
        isSensitive = false,
        isMarkdown = false,
        media = emptyList(),
        poll = null,
        addressed = emptyList(),
        idempotencyKey = "key",
        scheduledAt = null,
        language = null,
        savedAt = savedAt,
    )
