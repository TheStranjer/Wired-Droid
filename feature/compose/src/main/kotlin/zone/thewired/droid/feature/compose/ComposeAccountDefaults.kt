package zone.thewired.droid.feature.compose

import kotlinx.coroutines.flow.update
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.valueOrNull

/**
 * Starts the post as the account of [session] usually posts: at its default visibility, unless the reader
 * chose one or the server does not offer it, and with its media marked sensitive when the account says so.
 */
internal suspend fun ComposeViewModel.applyAccountDefaults(session: AccountSession?) {
    val profile = session?.run { profiles.editableProfile().valueOrNull() }
    val wanted = profile?.defaultVisibility
    val isSensitiveByDefault = profile?.isSensitiveByDefault == true
    debug("defaults: ${wanted?.name ?: "none"}, sensitive $isSensitiveByDefault")
    mutableState.update { draft ->
        val visible =
            if (wanted != null && !isVisibilityChosen && wanted in draft.availableVisibilities) {
                wanted
            } else {
                draft.visibility
            }
        draft.copy(visibility = visible, isSensitive = draft.isSensitive || isSensitiveByDefault)
    }
}
