package zone.thewired.droid

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import zone.thewired.droid.TestDoubles.FakeAccountRepository
import zone.thewired.droid.TestDoubles.account
import zone.thewired.droid.TestDoubles.storeOf
import zone.thewired.droid.TestDoubles.timelinePost
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.datastore.DraftStore
import zone.thewired.droid.core.datastore.StoredDraft
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PostThread
import zone.thewired.droid.core.protocol.session.ScheduledPost
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.feature.compose.ComposeDependencies
import zone.thewired.droid.feature.compose.ComposeStart
import zone.thewired.droid.feature.compose.ComposeViewModel
import zone.thewired.droid.feature.compose.DraftsViewModel
import zone.thewired.droid.feature.compose.MediaReader
import kotlin.time.Clock

/** Shared fakes of the tests that open the composer and the drafts list. */
internal object ComposeTestDoubles {
    /**
     * A factory of a composer view model of the first test account whose sends are answered with [sent],
     * for tests that open the Compose destination; it quotes the post [quoteId], which its thread serves.
     */
    fun composeViewModelFactory(
        sent: Outcome<Post> = Outcome.Success(timelinePost()),
        quoteId: String? = null,
    ): ViewModelProvider.Factory {
        val owner = account("1")
        val session = FakeAccountSession(account = owner.key)
        session.publishing.publish = { sent }
        session.publishing.schedule = { _, at -> Outcome.Success(ScheduledPost(id = "s1", at = at)) }
        val quoted = timelinePost().copy(id = "q1", content = "<p>Hello quoted</p>")
        session.timelines.thread = {
            Outcome.Success(PostThread(ancestors = emptyList(), focus = quoted, descendants = emptyList()))
        }
        val viewModel =
            ComposeViewModel(
                account = owner.key.storageKey,
                start = ComposeStart(quoteId = quoteId),
                dependencies =
                    ComposeDependencies(
                        sessions = SessionProvider { session },
                        accounts = FakeAccountRepository(listOf(owner)),
                        reader = MediaReader { null },
                        drafts = ListedDraftStore(),
                        clock = Clock.System,
                        log = LogSink { _, _, _ -> },
                        posts = storeOf(session),
                    ),
                savedState = SavedStateHandle(),
            )
        return viewModelFactory { initializer { viewModel } }
    }

    /** A factory of a drafts view model of the first test account that lists [drafts]. */
    fun draftsViewModelFactory(drafts: List<StoredDraft> = emptyList()): ViewModelProvider.Factory {
        val owner = account("1")
        val viewModel =
            DraftsViewModel(
                account = owner.key.storageKey,
                drafts = ListedDraftStore(drafts),
                accounts = FakeAccountRepository(listOf(owner)),
                log = LogSink { _, _, _ -> },
            )
        return viewModelFactory { initializer { viewModel } }
    }

    /** A draft store that lists [initial] until each is deleted; it saves nothing and restores nothing. */
    private class ListedDraftStore(
        initial: List<StoredDraft> = emptyList(),
    ) : DraftStore {
        private val kept = MutableStateFlow(initial)

        override fun drafts(account: String): Flow<List<StoredDraft>> = kept

        override suspend fun draft(
            account: String,
            context: String,
        ): StoredDraft? = null

        override suspend fun save(
            account: String,
            draft: StoredDraft,
        ) = Unit

        override suspend fun delete(
            account: String,
            context: String,
        ) {
            kept.update { list -> list.filterNot { it.context == context } }
        }
    }
}
