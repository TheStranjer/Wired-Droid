package zone.thewired.droid.feature.admin.reports

import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import zone.thewired.droid.core.protocol.admin.AdminReport

/** What the reports tests share. */
internal object ReportsFixtures {
    /** [reports] as a list that has finished loading. */
    fun loaded(reports: List<AdminReport>): Flow<PagingData<AdminReport>> {
        val done = LoadState.NotLoading(endOfPaginationReached = true)
        return flowOf(PagingData.from(reports, sourceLoadStates = LoadStates(done, done, done)))
    }
}
