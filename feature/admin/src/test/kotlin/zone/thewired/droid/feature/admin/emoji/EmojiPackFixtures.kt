package zone.thewired.droid.feature.admin.emoji

import androidx.compose.foundation.text.input.TextFieldState
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import zone.thewired.droid.core.protocol.admin.AdminPackEmoji
import zone.thewired.droid.core.testing.AdminSamples

/** What the emoji pack screen tests share. */
internal object EmojiPackFixtures {
    /** The two emoji of the sample pack. */
    val emoji: List<AdminPackEmoji> = listOf(AdminSamples.packEmoji("blob"), AdminSamples.packEmoji("blobcat"))

    /** The screen of the loaded sample pack. */
    val state: EmojiPackUiState =
        EmojiPackUiState(pack = AdminSamples.emojiPack(), isLoading = false, isSharedDraft = true)

    /** The fields as the sample pack fills them, with nothing typed for a new emoji. */
    fun fields(): EmojiPackFields =
        EmojiPackFields(
            description = TextFieldState("Blob emoji"),
            license = TextFieldState("Apache 2.0"),
            homepage = TextFieldState("https://blobs.example"),
            fallbackSource = TextFieldState(""),
            newShortcode = TextFieldState(""),
        )

    /** [shown] as a list that has finished loading. */
    fun loaded(shown: List<AdminPackEmoji>): Flow<PagingData<AdminPackEmoji>> {
        val done = LoadState.NotLoading(endOfPaginationReached = true)
        return flowOf(PagingData.from(shown, sourceLoadStates = LoadStates(done, done, done)))
    }
}
