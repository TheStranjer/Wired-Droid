package zone.thewired.droid.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.signout.AccountSignOut
import zone.thewired.droid.core.data.timeline.DefaultTimeline
import zone.thewired.droid.core.data.timeline.DefaultTimelines
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.EditableProfile
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PostingDefaults
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.valueOrNull
import javax.inject.Inject

/** The name this class writes its log lines under. */
private const val LOG_TAG = "AccountsViewModel"

/** The answer for an account without a session, which counts as signed out. */
private val SIGNED_OUT = Outcome.Failure(SessionError.Unauthorized)

/** The timelines every account can open on, in order. */
private val ALWAYS_OFFERED =
    listOf(DefaultTimeline.Home, DefaultTimeline.Local, DefaultTimeline.Federated)

/** Lists the signed-in accounts, switches and signs them out, and edits the active one's defaults. */
@HiltViewModel
public class AccountsViewModel
    @Inject
    constructor(
        /** The accounts on this phone. */
        private val accounts: AccountRepository,
        /** Signs accounts out on their servers, then forgets them. */
        private val signOuts: AccountSignOut,
        /** Opens the active account's session for its posting defaults. */
        private val sessions: SessionProvider,
        /** Which timeline each account opens on. */
        private val timelines: DefaultTimelines,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
    ) : ViewModel() {
        /** The active account's posting defaults as far as they are known. */
        private val defaults = MutableStateFlow(DefaultsState())

        /** The timeline the active account opens on, following the active account. */
        @OptIn(ExperimentalCoroutinesApi::class)
        private val opensOn: Flow<DefaultTimeline> =
            accounts.activeAccount.flatMapLatest { active ->
                active?.let { timelines.observe(it.key) } ?: flowOf(DefaultTimeline.Home)
            }

        /** The accounts, the active one and its defaults. */
        public val state: StateFlow<AccountsUiState> =
            combine(
                flow = accounts.accounts,
                flow2 = accounts.activeAccount,
                flow3 = defaults,
                flow4 = opensOn,
            ) { list, active, shown, chosen ->
                AccountsUiState(
                    accounts = list,
                    activeKey = active?.key,
                    postingDefaults = shown.postingDefaults,
                    isLoadingDefaults = shown.isLoading,
                    hasDefaultsSaveFailed = shown.hasSaveFailed,
                    defaultTimeline = chosen,
                    timelineChoices = active?.let { ALWAYS_OFFERED + listOfNotNull(shown.discovery) }.orEmpty(),
                )
            }.stateIn(scope = viewModelScope, started = SharingStarted.Eagerly, initialValue = AccountsUiState())

        init {
            viewModelScope.launch {
                accounts.activeAccount
                    .map { it?.key }
                    .distinctUntilChanged()
                    .collectLatest { key -> loadDefaults(key) }
            }
        }

        /** Makes [key] the active account. */
        public fun switchTo(key: AccountKey) {
            debug("switch requested: ${key.server.origin}")
            viewModelScope.launch { accounts.setActive(key) }
        }

        /** Signs [key] out; the account leaves the list when the sign-out is done. */
        public fun signOut(key: AccountKey) {
            debug("sign out requested: ${key.server.origin}")
            val _ = signOuts.signOut(key)
        }

        /** Saves [visibility] as the active account's default for new posts. */
        public fun setDefaultVisibility(visibility: Visibility) {
            saveDefaults { it.copy(visibility = visibility) }
        }

        /** Saves whether the active account's new posts start with their media marked sensitive. */
        public fun setDefaultSensitive(isSensitive: Boolean) {
            saveDefaults { it.copy(isSensitive = isSensitive) }
        }

        /** Makes [choice] the timeline the active account opens on; nothing without an active account. */
        public fun setDefaultTimeline(choice: DefaultTimeline) {
            val key = state.value.activeKey
            if (key == null) {
                debug("default timeline not kept: no active account")
                return
            }
            debug("default timeline requested: $choice for ${key.server.origin}")
            viewModelScope.launch { timelines.set(account = key, choice = choice) }
        }

        /**
         * Reads what the server of the account [key] offers to open on, and its posting defaults; none without
         * an account.
         */
        private suspend fun loadDefaults(key: AccountKey?) {
            if (key == null) {
                defaults.value = DefaultsState()
                return
            }
            defaults.value = DefaultsState(account = key, isLoading = true)
            debug("defaults requested: ${key.server.origin}")
            val session = sessions.session(key)
            val discovery = session?.run { capabilities.discoveryChoice() }
            debug("discovery timeline offered: ${discovery?.name ?: "none"}")
            defaults.update { it.copy(discovery = discovery) }
            val outcome = session?.run { profiles.editableProfile() } ?: SIGNED_OUT
            val loaded = outcome.valueOrNull()?.toPostingDefaults()
            defaults.value = DefaultsState(account = key, postingDefaults = loaded, discovery = discovery)
            if (loaded == null) {
                val reason = (outcome as? Outcome.Failure)?.run { error::class.simpleName }
                debug("defaults unavailable: ${reason ?: "not said"}")
            } else {
                debug("defaults arrived: ${loaded.visibility}, sensitive ${loaded.isSensitive}")
            }
        }

        /** Shows the shown defaults changed by [change] at once and saves them; nothing before they load. */
        private fun saveDefaults(change: (PostingDefaults) -> PostingDefaults) {
            val shown = defaults.value
            val old = shown.postingDefaults ?: return
            val key = shown.account ?: return
            val changed = change(old)
            defaults.value = shown.copy(postingDefaults = changed, hasSaveFailed = false)
            debug("defaults save requested: ${key.server.origin}")
            viewModelScope.launch { pushDefaults(key = key, old = old, changed = changed) }
        }

        /**
         * Saves [changed] on the server of the account [key]; a failure puts [old] back and notes it, unless
         * another account's defaults are shown by then.
         */
        private suspend fun pushDefaults(
            key: AccountKey,
            old: PostingDefaults,
            changed: PostingDefaults,
        ) {
            val outcome = sessions.session(key)?.run { profiles.updatePostingDefaults(changed) } ?: SIGNED_OUT
            when (outcome) {
                is Outcome.Success -> {
                    debug("defaults saved")
                }

                is Outcome.Failure -> {
                    debug("defaults save failed: ${outcome.error::class.simpleName.orEmpty()}")
                    defaults.update { shown ->
                        if (shown.account == key) shown.copy(postingDefaults = old, hasSaveFailed = true) else shown
                    }
                }
            }
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }

/** The discovery timeline a server with these capabilities offers to open on, or null when it has none. */
internal fun Capabilities.discoveryChoice(): DefaultTimeline? =
    when {
        has(Capability.ConnectedTimeline) -> DefaultTimeline.Connected
        has(Capability.TrendingPosts) -> DefaultTimeline.Trending
        else -> null
    }

/** The defaults part of the screen's state: what was read from the active account's server. */
private data class DefaultsState(
    /** The account these belong to, so a change or a late failure never lands on another account. */
    val account: AccountKey? = null,
    /** The defaults, or null while they load or when the server does not say. */
    val postingDefaults: PostingDefaults? = null,
    /** Whether they are still loading. */
    val isLoading: Boolean = false,
    /** Whether the last change could not be saved. */
    val hasSaveFailed: Boolean = false,
    /** The discovery timeline the active account's server offers, or null. */
    val discovery: DefaultTimeline? = null,
)

/** The posting defaults this profile states, or null when its server does not say who posts reach. */
internal fun EditableProfile.toPostingDefaults(): PostingDefaults? =
    defaultVisibility?.let { PostingDefaults(visibility = it, isSensitive = isSensitiveByDefault == true) }
