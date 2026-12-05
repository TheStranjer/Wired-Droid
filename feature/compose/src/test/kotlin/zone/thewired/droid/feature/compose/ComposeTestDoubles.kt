package zone.thewired.droid.feature.compose

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.datastore.DraftStore
import zone.thewired.droid.core.datastore.StoredDraft
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.model.MediaType
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.ServerLimits
import zone.thewired.droid.core.protocol.session.MediaUpload
import zone.thewired.droid.core.testing.SampleData
import kotlin.time.Clock
import kotlin.time.Instant

/** Shared fakes and sample values of this module's tests. */
internal object ComposeTestDoubles {
    /** The moment the screens are drawn at, a day after the sample posts were written. */
    val now: Instant = Instant.fromEpochSeconds(1_700_086_400L)

    /** The signed-in account's own handle. */
    val me: Handle = Handle(user = "me", host = "example.com")

    /** The account the composer writes as, with the server's [features] and [limits]. */
    fun account(
        features: Set<Capability> = emptySet(),
        limits: ServerLimits = ServerLimits.DEFAULT,
    ): StoredAccount =
        StoredAccount(
            key = SampleData.accountKey(),
            handle = me,
            displayName = "Me",
            avatarUrl = null,
            capabilities = Capabilities(features),
            limits = limits,
        )

    /**
     * A post to reply to, written by `@lain@wired.example` without avatar, media or poll, that mentions
     * [mentions], is seen by [visibility] and carries the content warning [spoilerText].
     */
    fun target(
        mentions: List<Handle> = emptyList(),
        visibility: Visibility = Visibility.Public,
        spoilerText: String = "",
    ): Post {
        val sample = SampleData.post("7")
        return sample.copy(
            author =
                sample.author.copy(
                    handle = Handle(user = "lain", host = "wired.example"),
                    displayName = "Lain",
                    avatarUrl = null,
                    emojis = emptyList(),
                ),
            content = "<p>Hello target</p>",
            spoilerText = spoilerText,
            isSensitive = false,
            visibility = visibility,
            media = emptyList(),
            poll = null,
            mentions = mentions,
            emojis = emptyList(),
            reactions = emptyList(),
        )
    }

    /** Media actions that write what was asked into [calls], one line each, such as `remove media-1`. */
    fun mediaActions(calls: MutableList<String> = mutableListOf()): MediaActions =
        MediaActions(
            onAdd = { calls += "add" },
            onDescriptionChange = { id, text -> calls += "describe $id $text" },
            onRemove = { calls += "remove $it" },
            onRetry = { calls += "retry $it" },
            onToggleSensitive = { calls += "sensitive" },
            onDismissExpired = { calls += "dismiss expired" },
        )

    /** Poll actions that write what was asked into [calls], one line each, such as `option 0 yes`. */
    fun pollActions(calls: MutableList<String> = mutableListOf()): PollActions =
        PollActions(
            onAdd = { calls += "add poll" },
            onRemove = { calls += "remove poll" },
            onOptionChange = { index, text -> calls += "option $index $text" },
            onAddOption = { calls += "add option" },
            onRemoveOption = { calls += "remove option $it" },
            onDurationChange = { calls += "duration $it" },
            onToggleMultiple = { calls += "multiple" },
        )

    /** Reply recovery actions that write what was asked into [calls], one word each, such as `retry`. */
    fun replyActions(calls: MutableList<String> = mutableListOf()): ReplyRecoveryActions =
        ReplyRecoveryActions(
            onRetry = { calls += "retry" },
            onContinue = { calls += "continue" },
            onKeepFollowersOnly = { calls += "keep" },
            onMakePublic = { calls += "public" },
            onDiscard = { calls += "discard" },
        )

    /** What the server answers to an upload: a picture with the id [id]. */
    fun attachment(id: String): MediaAttachment =
        MediaAttachment(
            id = id,
            type = MediaType.Image,
            url = "https://wired.example/media/$id.png",
            previewUrl = null,
            description = null,
            blurhash = null,
            width = null,
            height = null,
        )

    /**
     * A reader that serves a small PNG named after the end of each URI, except the URIs in [unreadable].
     * While [gate] is set, reading waits for it, so a test can act while a file is being read.
     */
    class FakeMediaReader : MediaReader {
        /** The URIs that cannot be read. */
        val unreadable: MutableSet<String> = mutableSetOf()

        /** Every URI read so far, in order. */
        val reads: MutableList<String> = mutableListOf()

        /** When set, every read waits until it completes. */
        var gate: CompletableDeferred<Unit>? = null

        override suspend fun read(uri: String): MediaUpload? {
            reads += uri
            gate?.await()
            return if (uri in unreadable) {
                null
            } else {
                MediaUpload(
                    fileName = uri.substringAfterLast('/'),
                    mimeType = "image/png",
                    description = "",
                    bytes = uri.toByteArray(),
                )
            }
        }
    }

    /** A draft store that keeps drafts in memory, newest first, and records each call in [calls]. */
    class FakeDraftStore : DraftStore {
        /** The drafts of each account. */
        val kept = MutableStateFlow<Map<String, List<StoredDraft>>>(emptyMap())

        /** Every save and delete so far, in order, such as `save new`. */
        val calls = mutableListOf<String>()

        /** When set, every lookup waits until it completes. */
        var gate: CompletableDeferred<Unit>? = null

        override fun drafts(account: String): Flow<List<StoredDraft>> = kept.map { it[account].orEmpty() }

        override suspend fun draft(
            account: String,
            context: String,
        ): StoredDraft? {
            gate?.await()
            return kept.value[account].orEmpty().firstOrNull { it.context == context }
        }

        override suspend fun save(
            account: String,
            draft: StoredDraft,
        ) {
            calls += "save ${draft.context}"
            kept.update { all ->
                val others = all[account].orEmpty().filterNot { it.context == draft.context }
                all + (account to listOf(draft) + others)
            }
        }

        override suspend fun delete(
            account: String,
            context: String,
        ) {
            calls += "delete $context"
            kept.update { all -> all + (account to all[account].orEmpty().filterNot { it.context == context }) }
        }
    }

    /** The view model's dependencies, with in-memory drafts and a clock fixed at [now]. */
    fun dependencies(
        sessions: SessionProvider,
        accounts: AccountRepository,
        log: LogSink,
        reader: MediaReader = FakeMediaReader(),
        drafts: DraftStore = FakeDraftStore(),
        now: Instant = Instant.fromEpochMilliseconds(1_000),
        posts: PostStore = testPostStore(sessions),
    ): ComposeDependencies =
        ComposeDependencies(
            sessions = sessions,
            accounts = accounts,
            reader = reader,
            drafts = drafts,
            clock =
                object : Clock {
                    override fun now(): Instant = now
                },
            log = log,
            posts = posts,
        )

    /** A post store over [sessions] whose requests run on their own threads, as a screen's would. */
    fun testPostStore(sessions: SessionProvider): PostStore =
        PostStore(
            sessions = sessions,
            scope = CoroutineScope(SupervisorJob()),
            log = LogSink { _, _, _ -> },
        )

    /** An account repository held in memory. */
    class FakeAccountRepository(
        initial: List<StoredAccount> = emptyList(),
    ) : AccountRepository {
        override val accounts = MutableStateFlow(initial)
        override val activeAccount = MutableStateFlow(initial.firstOrNull())

        override suspend fun add(
            account: StoredAccount,
            token: String,
        ) {
            accounts.value = accounts.value + account
        }

        override suspend fun remove(key: AccountKey) {
            accounts.value = accounts.value.filterNot { it.key == key }
        }

        override suspend fun setActive(key: AccountKey) {
            activeAccount.value = accounts.value.firstOrNull { it.key == key }
        }
    }
}
