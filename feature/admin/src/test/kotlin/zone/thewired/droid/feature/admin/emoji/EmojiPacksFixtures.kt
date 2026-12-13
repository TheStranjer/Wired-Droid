package zone.thewired.droid.feature.admin.emoji

import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import zone.thewired.droid.core.protocol.admin.AdminEmojiPack
import zone.thewired.droid.core.protocol.admin.AdminEmojiPackMetadata
import zone.thewired.droid.core.testing.AdminSamples

/** What the emoji packs tests share. */
internal object EmojiPacksFixtures {
    /** A shared pack with a description, and one that says nothing about itself. */
    val packs: List<AdminEmojiPack> =
        listOf(
            AdminSamples.emojiPack("blobs", 2),
            AdminSamples.emojiPack("cats", 1).copy(metadata = AdminEmojiPackMetadata()),
        )

    /** [shown] as a list that has finished loading. */
    fun loaded(shown: List<AdminEmojiPack>): Flow<PagingData<AdminEmojiPack>> {
        val done = LoadState.NotLoading(endOfPaginationReached = true)
        return flowOf(PagingData.from(shown, sourceLoadStates = LoadStates(done, done, done)))
    }
}
