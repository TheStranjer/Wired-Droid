package zone.thewired.droid.feature.autoscrobble

import kotlinx.coroutines.flow.MutableStateFlow
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.data.listens.ListenDelivery
import zone.thewired.droid.core.data.listens.ListenQueue
import zone.thewired.droid.core.data.listens.PendingListen
import zone.thewired.droid.core.datastore.AutoScrobbleRepository
import zone.thewired.droid.core.datastore.AutoScrobbleSettings
import zone.thewired.droid.core.datastore.PlayProgressStore
import zone.thewired.droid.core.datastore.SavedPlays
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.ProtocolId
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.ServerLimits
import zone.thewired.droid.core.protocol.session.ScrobbleDraft
import kotlin.time.Instant

/** The fakes of the auto-scrobbler's tests. */
internal object AutoScrobbleTestDoubles {
    /** An account on `example.social` with the server id [id]. */
    fun account(id: String): StoredAccount =
        StoredAccount(
            key = AccountKey(ProtocolId("proto"), ServerAddress("example.social"), id),
            handle = Handle("user$id", "example.social"),
            displayName = "User $id",
            avatarUrl = null,
            capabilities = Capabilities(emptySet()),
            limits = ServerLimits.DEFAULT,
        )

    /** A delivery over [queue] with no sessions, so it drops every account of a confirmed listen. */
    fun delivery(
        queue: ListenQueue,
        log: LogSink,
    ): ListenDelivery = ListenDelivery(queue, SessionProvider { null }, log)

    /** An unconfirmed listen with the id [id], for one account. */
    fun listen(id: String): PendingListen =
        PendingListen(
            id = id,
            player = "com.spotify.music",
            draft = ScrobbleDraft(title = "Duvet", artist = "bôa"),
            accounts = setOf(account("1").key.storageKey),
            isConfirmed = false,
            queuedAt = Instant.fromEpochMilliseconds(0),
        )

    /** A notifier that records what it was asked to show and remove. */
    class RecordingNotifier : ListenNotifier {
        /** The ids of the listens shown, in order. */
        val shown: MutableList<String> = mutableListOf()

        /** The ids of the listens removed, in order. */
        val cancelled: MutableList<String> = mutableListOf()

        /** Every time the choice notification was shown (true) or removed (false), in order. */
        val choices: MutableList<Boolean> = mutableListOf()

        override fun show(listen: PendingListen) {
            shown += listen.id
        }

        override fun cancel(id: String) {
            cancelled += id
        }

        override fun showChoice() {
            choices += true
        }

        override fun cancelChoice() {
            choices += false
        }
    }

    /** A listener recovery that answers [next] and counts what it was asked. */
    class FakeListenerRecovery : ListenerRecovery {
        /** What the next check finds. */
        var next = ListenerStatus.Running

        override val status = MutableStateFlow<ListenerStatus?>(null)

        /** How many times [recheck] was called. */
        var rechecks = 0

        /** How many times [recheckSoon] was called. */
        var soonRechecks = 0

        override fun recheck(): ListenerStatus {
            rechecks++
            status.value = next
            return next
        }

        override fun recheckSoon() {
            soonRechecks++
        }
    }

    /** Checks of staying alive that answer what they are set to. */
    class FakeStayRunningChecks : StayRunningChecks {
        /** What [isBatteryExempt] answers. */
        var isExempt = false

        /** What [hasAutostartPage] answers. */
        var hasPage = false

        override fun isBatteryExempt(): Boolean = isExempt

        override fun hasAutostartPage(): Boolean = hasPage
    }

    /** A keep-listening switch that records the settings stored at each [sync]. */
    class FakeKeepListening(
        /** The settings read at each call. */
        private val repository: FakeAutoScrobbleRepository,
    ) : KeepListening {
        /** The stored settings at each call, in order. */
        val syncs: MutableList<AutoScrobbleSettings> = mutableListOf()

        override fun sync() {
            syncs += repository.settings.value
        }
    }

    /** A contest between players that records the picks. */
    class FakePlayerContest(
        initial: List<String> = emptyList(),
    ) : PlayerContest {
        override val contested = MutableStateFlow(initial)

        /** Every player picked, in order. */
        val chosen: MutableList<String> = mutableListOf()

        override fun choose(player: String) {
            chosen += player
        }
    }

    /** Auto-scrobble settings held in memory. */
    class FakeAutoScrobbleRepository(
        initial: AutoScrobbleSettings,
    ) : AutoScrobbleRepository {
        override val settings = MutableStateFlow(initial)

        override suspend fun update(transform: (AutoScrobbleSettings) -> AutoScrobbleSettings) {
            settings.value = transform(settings.value)
        }
    }

    /** The plays in progress, held in memory. */
    class FakePlayProgressStore : PlayProgressStore {
        /** What is saved now. */
        var stored: SavedPlays? = null

        override suspend fun saved(): SavedPlays? = stored

        override suspend fun save(plays: SavedPlays) {
            stored = plays
        }

        override suspend fun clear() {
            stored = null
        }
    }

    /** The signed-in accounts, held in memory. */
    class FakeAccountRepository(
        initial: List<StoredAccount>,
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

    /** A listen queue in memory that records what happens to it. */
    class RecordingListenQueue : ListenQueue {
        override val listens = MutableStateFlow(emptyList<PendingListen>())

        /** Every listen added, in order. */
        val added: MutableList<PendingListen> = mutableListOf()

        /** Every listen id and account marked done, in order. */
        val done: MutableList<Pair<String, String>> = mutableListOf()

        /** Every listen id and draft confirmed, in order. */
        val confirmed: MutableList<Pair<String, ScrobbleDraft>> = mutableListOf()

        /** Every listen id discarded, in order. */
        val discarded: MutableList<String> = mutableListOf()

        override suspend fun add(listen: PendingListen) {
            added += listen
            listens.value = listens.value + listen
        }

        override suspend fun confirm(
            id: String,
            draft: ScrobbleDraft,
        ) {
            confirmed += id to draft
            listens.value = listens.value.map { if (it.id == id) it.copy(draft = draft, isConfirmed = true) else it }
        }

        override suspend fun discard(id: String) {
            discarded += id
            listens.value = listens.value.filterNot { it.id == id }
        }

        override suspend fun markDone(
            id: String,
            account: String,
        ) {
            done += id to account
            listens.value =
                listens.value
                    .map { if (it.id == id) it.copy(accounts = it.accounts - account) else it }
                    .filter { it.accounts.isNotEmpty() }
        }
    }
}
