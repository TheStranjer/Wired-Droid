package zone.thewired.droid.feature.settings.filters

import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.protocol.session.ContentFilter
import zone.thewired.droid.core.protocol.session.FilterApi
import zone.thewired.droid.core.protocol.session.FilterDraft
import zone.thewired.droid.core.protocol.session.FilterKeyword
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.time.Instant

/** This state held to what the server can do: without filter groups, filters only hide and skip profiles. */
internal fun FilterEditorUiState.restricted(): FilterEditorUiState =
    if (hasFilterGroups) {
        this
    } else {
        copy(action = FilterAction.Hide, contexts = contexts - FilterContext.Account)
    }

/** This state showing the saved [filter]; an expiry still ahead of [now] is kept. */
internal fun FilterEditorUiState.showing(
    filter: ContentFilter,
    now: Instant,
): FilterEditorUiState {
    val end = filter.expiresAt
    return copy(
        isLoading = false,
        contexts = filter.contexts,
        action = filter.action,
        expiresAt = end,
        expiry = if (end != null && end > now) FilterExpiry.Kept else FilterExpiry.Never,
    ).restricted()
}

/** How many seconds from [now] a filter saved from this state applies, or null for always. */
internal fun FilterEditorUiState.secondsToExpiry(now: Instant): Long? =
    if (expiry == FilterExpiry.Kept) {
        expiresAt?.let { (it - now).inWholeSeconds.coerceAtLeast(minimumValue = 1) }
    } else {
        expiry.seconds
    }

/** This row as a keyword to save, its text trimmed. */
internal fun KeywordRow.toKeyword(): FilterKeyword =
    FilterKeyword(id = id, keyword = text.text.trim().toString(), isWholeWord = isWholeWord)

/** The filter [filterId] among the listed ones; a list without it is [SessionError.NotFound]. */
internal fun Outcome<List<ContentFilter>>.pick(filterId: String): Outcome<ContentFilter> =
    when (this) {
        is Outcome.Success -> {
            value
                .firstOrNull { it.id == filterId }
                ?.let { Outcome.Success(it) }
                ?: Outcome.Failure(SessionError.NotFound)
        }

        is Outcome.Failure -> {
            this
        }
    }

/** Creates [draft] as a new filter, or replaces [filterId] with it; without an api the account is signed out. */
internal suspend fun FilterApi?.save(
    filterId: String?,
    draft: FilterDraft,
): Outcome<ContentFilter> =
    when {
        this == null -> Outcome.Failure(SessionError.Unauthorized)
        filterId == null -> create(draft)
        else -> update(filterId = filterId, draft = draft)
    }
