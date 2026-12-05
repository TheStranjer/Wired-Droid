package zone.thewired.droid.feature.profile

import kotlinx.coroutines.Deferred
import zone.thewired.droid.core.model.Profile
import zone.thewired.droid.core.model.Relationship
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.valueOrNull

/** How many listens the profile shows. */
private const val RECENT_LISTENS = 3

/**
 * The header of the profile of [accountId] as the server has it now, read through the session this looks
 * up; without a session the account counts as signed out.
 */
internal suspend fun Deferred<AccountSession?>.fetchHeader(
    accountId: String,
    isSelf: Boolean,
): ProfileHeaderState =
    await()?.loadHeader(accountId, isSelf)
        ?: ProfileHeaderState.Failed(SessionError.Unauthorized)

/**
 * The header of the profile of [accountId], read through this session: the profile, how the account
 * relates to it (unless [isSelf]) and, where the server keeps them, the latest listens. A failure of
 * the profile or relationship call becomes [ProfileHeaderState.Failed].
 */
internal suspend fun AccountSession.loadHeader(
    accountId: String,
    isSelf: Boolean,
): ProfileHeaderState {
    val state =
        when (val outcome = profiles.profile(accountId)) {
            is Outcome.Success -> loadRelationship(outcome.value, accountId, isSelf)
            is Outcome.Failure -> ProfileHeaderState.Failed(outcome.error)
        }
    return withListens(state, accountId)
}

/** [state] with the account's latest listens, where the server keeps them; a failure leaves none. */
private suspend fun AccountSession.withListens(
    state: ProfileHeaderState,
    accountId: String,
): ProfileHeaderState {
    if (state !is ProfileHeaderState.Loaded || !capabilities.has(Capability.Scrobbles)) return state
    val page = scrobbles.scrobbles(accountId = accountId, cursor = null).valueOrNull()
    return state.copy(listens = page?.items.orEmpty().take(RECENT_LISTENS))
}

/** The loaded header of [profile]; the relationship is asked for only when the profile is not the account's own. */
private suspend fun AccountSession.loadRelationship(
    profile: Profile,
    accountId: String,
    isSelf: Boolean,
): ProfileHeaderState {
    if (isSelf) {
        return ProfileHeaderState.Loaded(
            profile = profile,
            relationship = null,
            isSelf = true,
            isFollowBusy = false,
        )
    }
    return when (val outcome = profiles.relationship(accountId)) {
        is Outcome.Success -> {
            ProfileHeaderState.Loaded(
                profile = profile,
                relationship = outcome.value,
                isSelf = false,
                isFollowBusy = false,
            )
        }

        is Outcome.Failure -> {
            ProfileHeaderState.Failed(outcome.error)
        }
    }
}

/** This state once a follow request is over: the follow button is free and [updated], if any, is the relationship. */
internal fun ProfileHeaderState.finishedFollow(updated: Relationship?): ProfileHeaderState =
    if (this is ProfileHeaderState.Loaded) {
        copy(relationship = updated ?: relationship, isFollowBusy = false)
    } else {
        this
    }

/** This state once a refresh is over without a newer copy: a loaded profile stays as it is, no longer refreshing. */
internal fun ProfileHeaderState.finishedRefresh(): ProfileHeaderState =
    if (this is ProfileHeaderState.Loaded) {
        copy(isRefreshing = false)
    } else {
        this
    }
