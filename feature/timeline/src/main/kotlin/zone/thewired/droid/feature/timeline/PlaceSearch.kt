package zone.thewired.droid.feature.timeline

import zone.thewired.droid.core.model.TimelineKeyOrder
import zone.thewired.droid.core.model.isNewer

/** The most pages of older posts loaded while looking for the saved place. */
internal const val MAX_OLDER_PAGES: Int = 5

/** What the search for the saved place sees of the list. */
internal data class LoadedPosts(
    /** The timeline keys of the loaded posts, newest first. */
    val keys: List<String>,
    /** Whether the list is being loaded again. */
    val isRefreshing: Boolean,
    /** Whether a load failed. */
    val hasFailed: Boolean,
    /** Whether the loaded posts start at the newest the list holds. */
    val isNewestLoaded: Boolean,
    /** Whether there is nothing older left to load. */
    val isOldestLoaded: Boolean,
    /** Whether the list is a saved copy, whose newest post may be older than the server's. */
    val isSavedCopy: Boolean,
)

/** What the search for the saved place does next. */
internal sealed interface SearchStep {
    /** The post is at [index] of the loaded posts; the search is over. */
    data class Found(
        /** Where the post is. */
        val index: Int,
    ) : SearchStep

    /** The search is over without the post. */
    data class GiveUp(
        /** Whether the post was looked for as far back as the search goes, not stopped by a failed load. */
        val isTooFarBack: Boolean,
    ) : SearchStep

    /** Something is still loading. */
    data object Wait : SearchStep

    /** Posts newer than the loaded ones are needed. */
    data object LoadNewer : SearchStep

    /** The next page of older posts is needed. */
    data object LoadOlder : SearchStep

    /** The saved copy has to be brought up to date from the server. */
    data object Refresh : SearchStep
}

/**
 * Looks for the post [key] in a list as it loads: first among the newer posts, bringing a saved copy up to date
 * when the post is newer than all of it, then page by page among the older ones, up to [MAX_OLDER_PAGES].
 */
internal class PlaceSearch(
    /** The timeline key of the post looked for. */
    private val key: String,
) {
    /** How many pages of older posts have been asked for. */
    private var pages = 0

    /** The oldest post that was loaded when the last older page was asked for, or null before the first. */
    private var askedBelow: String? = null

    /** Whether the saved copy has been asked to catch up. */
    private var hasRefreshed = false

    /** What to do now that the list holds [posts]. */
    fun next(posts: LoadedPosts): SearchStep {
        val index = posts.keys.indexOf(key)
        return when {
            index >= 0 -> SearchStep.Found(index)
            posts.hasFailed -> SearchStep.GiveUp(isTooFarBack = false)
            posts.isRefreshing || posts.keys.isEmpty() -> SearchStep.Wait
            !posts.isNewestLoaded -> SearchStep.LoadNewer
            isBehind(posts) -> refresh()
            else -> older(posts)
        }
    }

    /** Whether [posts] are a saved copy that ends before the post looked for and has not caught up yet. */
    private fun isBehind(posts: LoadedPosts): Boolean =
        !hasRefreshed && posts.isSavedCopy && TimelineKeyOrder.isNewer(key = key, than = posts.keys.first())

    /** Asks the saved copy to catch up, once. */
    private fun refresh(): SearchStep {
        hasRefreshed = true
        return SearchStep.Refresh
    }

    /** Asks for older posts than [posts] while there are some and the search may go further. */
    private fun older(posts: LoadedPosts): SearchStep {
        val oldest = posts.keys.last()
        // A page counts only when it reaches further back: a saved copy reloading itself does not.
        val isDeeper = askedBelow?.let { TimelineKeyOrder.isNewer(key = it, than = oldest) } != false
        val isSpent = isDeeper && pages == MAX_OLDER_PAGES
        if (posts.isOldestLoaded || isSpent) {
            return SearchStep.GiveUp(isTooFarBack = true)
        }
        if (isDeeper) {
            pages++
            askedBelow = oldest
        }
        return SearchStep.LoadOlder
    }
}
