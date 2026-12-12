package zone.thewired.droid.feature.admin.users

import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import zone.thewired.droid.core.protocol.admin.AdminUser

/** What the users tests share. */
internal object UsersFixtures {
    /** [users] as a list that has finished loading. */
    fun loaded(users: List<AdminUser>): Flow<PagingData<AdminUser>> {
        val done = LoadState.NotLoading(endOfPaginationReached = true)
        return flowOf(PagingData.from(users, sourceLoadStates = LoadStates(done, done, done)))
    }
}
