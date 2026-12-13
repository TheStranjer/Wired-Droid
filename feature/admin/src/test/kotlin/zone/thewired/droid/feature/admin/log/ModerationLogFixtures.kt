package zone.thewired.droid.feature.admin.log

import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import zone.thewired.droid.core.protocol.admin.AdminLogEntry
import kotlin.time.Instant

/** What the moderation log tests share. */
internal object ModerationLogFixtures {
    /** One hour after the sample entries happened. */
    val now: Instant = Instant.fromEpochSeconds(1_765_540_800L + 3_600)

    /** [entries] as a list that has finished loading. */
    fun loaded(entries: List<AdminLogEntry>): Flow<PagingData<AdminLogEntry>> {
        val done = LoadState.NotLoading(endOfPaginationReached = true)
        return flowOf(PagingData.from(entries, sourceLoadStates = LoadStates(done, done, done)))
    }
}
