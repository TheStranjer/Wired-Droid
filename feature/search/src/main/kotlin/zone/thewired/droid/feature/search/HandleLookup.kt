package zone.thewired.droid.feature.search

import kotlinx.coroutines.Deferred
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SearchResults

/** The fewest letters the last part of a host name has, as in `.fr`. */
private const val MIN_TOP_LEVEL_LENGTH = 2

/**
 * The handle [text] names when it is worth asking the server to fetch: a full handle whose host has a dot and a
 * top-level part of two or more letters; null for anything else, such as a half-typed host.
 */
internal fun lookupHandle(text: String): Handle? {
    val handle = Handle.parse(text) ?: return null
    val topLevel = handle.host.substringAfterLast(delimiter = '.', missingDelimiterValue = "")
    return handle.takeIf { topLevel.length >= MIN_TOP_LEVEL_LENGTH && topLevel.all { char -> char.isLetter() } }
}

/** Whether this account is the one [handle] names; the user part is not case sensitive. */
internal fun Author.isNamed(handle: Handle): Boolean =
    this.handle.host == handle.host && this.handle.user.equals(handle.user, ignoreCase = true)

/** These results with [author] as the first account, and without it further down. */
internal fun SearchResults.withAuthorFirst(author: Author): SearchResults =
    copy(accounts = listOf(author) + accounts.filterNot { it.id == author.id })

/** These results with the accounts [handle] names first. */
internal fun SearchResults.withHandleFirst(handle: Handle): SearchResults {
    val (named, others) = accounts.partition { it.isNamed(handle) }
    return copy(accounts = named + others)
}

/**
 * What the answer [found] to a search for [handle] leads to, given the [lookup] of that account started
 * alongside it. An account with the handle already in [found] goes first and the lookup is cancelled; otherwise
 * the lookup's answer decides: its account first, or [found] as it is with [handle] noted as not found. Each
 * step is told to [note].
 */
internal suspend fun lookedUp(
    found: SearchResults,
    handle: Handle,
    lookup: Deferred<Outcome<Author>>,
    note: (String) -> Unit,
): SearchUiState.Results {
    if (found.accounts.any { it.isNamed(handle) }) {
        lookup.cancel()
        note("handle already in results")
        return SearchUiState.Results(found.withHandleFirst(handle))
    }
    return when (val outcome = lookup.await()) {
        is Outcome.Success -> {
            note("handle resolved")
            SearchUiState.Results(found.withAuthorFirst(outcome.value))
        }

        is Outcome.Failure -> {
            note("handle not resolved: ${outcome.error}")
            SearchUiState.Results(found, unfoundHandle = handle)
        }
    }
}
