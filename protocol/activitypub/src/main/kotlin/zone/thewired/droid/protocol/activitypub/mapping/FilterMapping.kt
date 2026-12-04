package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.model.PostFilter
import zone.thewired.droid.core.protocol.session.ContentFilter
import zone.thewired.droid.core.protocol.session.FilterKeyword
import zone.thewired.droid.protocol.activitypub.api.entity.FilterEntity
import zone.thewired.droid.protocol.activitypub.api.entity.FilterResultEntity
import zone.thewired.droid.protocol.activitypub.api.entity.LegacyFilterEntity

/** Maps a wire context name, ignoring case, to a [FilterContext]; null for a name this client does not know. */
internal fun String.toFilterContext(): FilterContext? =
    when (lowercase()) {
        "home" -> FilterContext.Home
        "notifications" -> FilterContext.Notifications
        "public" -> FilterContext.Public
        "thread" -> FilterContext.Thread
        "account" -> FilterContext.Account
        else -> null
    }

/** Maps a wire filter action, ignoring case: `hide` hides; `warn`, `blur` and anything unknown warn. */
internal fun String.toFilterAction(): FilterAction =
    if (equals("hide", ignoreCase = true)) FilterAction.Hide else FilterAction.Warn

/** Maps this filter to the [PostFilter] a matching post carries; unknown contexts are dropped. */
internal fun FilterEntity.toPostFilter(): PostFilter =
    PostFilter(
        id = id,
        title = title,
        action = filterAction.toFilterAction(),
        contexts = context.mapNotNull { it.toFilterContext() }.toSet(),
    )

/** The filters of these results, each once (by id), in the order the server listed them. */
internal fun List<FilterResultEntity>.toPostFilters(): List<PostFilter> =
    mapNotNull { it.filter?.toPostFilter() }.distinctBy { it.id }

/** Maps this filter, with its keywords, to a [ContentFilter]; unknown contexts are dropped. */
internal fun FilterEntity.toContentFilter(): ContentFilter =
    ContentFilter(
        id = id,
        title = title,
        contexts = context.mapNotNull { it.toFilterContext() }.toSet(),
        action = filterAction.toFilterAction(),
        keywords = keywords.map { FilterKeyword(id = it.id, keyword = it.keyword, isWholeWord = it.isWholeWord) },
        expiresAt = parseInstantOrNull(expiresAt),
    )

/** Maps this v1 filter to a [ContentFilter] titled by its phrase, with the phrase as its one keyword. */
internal fun LegacyFilterEntity.toContentFilter(): ContentFilter =
    ContentFilter(
        id = id,
        title = phrase,
        contexts = context.mapNotNull { it.toFilterContext() }.toSet(),
        action = if (isIrreversible) FilterAction.Hide else FilterAction.Warn,
        keywords = listOf(FilterKeyword(id = id, keyword = phrase, isWholeWord = isWholeWord)),
        expiresAt = parseInstantOrNull(expiresAt),
    )

/** The wire name of this context. */
internal fun FilterContext.toWire(): String = name.lowercase()

/** The wire name of this action. */
internal fun FilterAction.toWire(): String = name.lowercase()
