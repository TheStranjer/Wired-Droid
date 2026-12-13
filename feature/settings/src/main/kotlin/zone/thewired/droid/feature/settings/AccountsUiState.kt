package zone.thewired.droid.feature.settings

import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.data.timeline.DefaultTimeline
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.session.PostingDefaults

/** What the accounts screen shows: every signed-in account, which one is active, and its defaults. */
public data class AccountsUiState(
    /** The accounts, in the order they were added. */
    val accounts: List<StoredAccount> = emptyList(),
    /** The key of the active account, or null when there is none. */
    val activeKey: AccountKey? = null,
    /** The active account's posting defaults, or null while they load or when its server does not say. */
    val postingDefaults: PostingDefaults? = null,
    /** Whether the active account's posting defaults are still loading. */
    val isLoadingDefaults: Boolean = false,
    /** Whether the last change to the posting defaults could not be saved. */
    val hasDefaultsSaveFailed: Boolean = false,
    /** The timeline the active account opens on. */
    val defaultTimeline: DefaultTimeline = DefaultTimeline.Home,
    /** The timelines the active account can open on, in order. */
    val timelineChoices: List<DefaultTimeline> = emptyList(),
)
