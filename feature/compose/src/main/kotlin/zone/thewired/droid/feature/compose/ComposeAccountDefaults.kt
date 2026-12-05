package zone.thewired.droid.feature.compose

import kotlinx.coroutines.flow.update
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.valueOrNull

/**
 * Starts the post as the account of [session] usually posts: at its default visibility, unless the reader
 * chose one or the server does not offer it, in its default language, unless the reader chose one, and with
 * its media marked sensitive when the account says so.
 */
internal suspend fun ComposeViewModel.applyAccountDefaults(session: AccountSession?) {
    val profile = session?.run { profiles.editableProfile().valueOrNull() }
    val wanted = profile?.defaultVisibility
    val language = profile?.defaultLanguage
    val isSensitiveByDefault = profile?.isSensitiveByDefault == true
    val visibilityName = wanted?.name ?: "none"
    val languageCode = language ?: "none"
    debug("account defaults: visibility $visibilityName, language $languageCode, sensitive $isSensitiveByDefault")
    mutableState.update { draft ->
        val visible =
            if (wanted != null && !isVisibilityChosen && wanted in draft.availableVisibilities) {
                wanted
            } else {
                draft.visibility
            }
        draft.copy(
            visibility = visible,
            isSensitive = draft.isSensitive || isSensitiveByDefault,
            defaultLanguage = language,
            language = draft.language ?: language,
        )
    }
}
