package zone.thewired.droid.feature.compose

import kotlinx.coroutines.flow.update
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome

/**
 * Starts the post at the default visibility of the account of [session], unless the reader chose one or the
 * server does not offer it.
 */
internal suspend fun ComposeViewModel.applyDefaultVisibility(session: AccountSession?) {
    val outcome = session?.run { profiles.editableProfile() }
    val wanted = (outcome as? Outcome.Success)?.run { value.defaultVisibility }
    debug("default visibility: ${wanted?.name ?: "none"}")
    mutableState.update { draft ->
        if (wanted != null && !isVisibilityChosen && wanted in draft.availableVisibilities) {
            draft.copy(visibility = wanted)
        } else {
            draft
        }
    }
}
