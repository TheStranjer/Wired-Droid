package zone.thewired.droid.feature.profile

import zone.thewired.droid.core.model.Profile
import zone.thewired.droid.core.model.Relationship
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome

/**
 * The header of the profile of [accountId], read through this session: the profile and, unless
 * [isSelf], how the account relates to it. A failure of either call becomes [ProfileHeaderState.Failed].
 */
internal suspend fun AccountSession.loadHeader(
    accountId: String,
    isSelf: Boolean,
): ProfileHeaderState =
    when (val outcome = profiles.profile(accountId)) {
        is Outcome.Success -> loadRelationship(outcome.value, accountId, isSelf)
        is Outcome.Failure -> ProfileHeaderState.Failed(outcome.error)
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
