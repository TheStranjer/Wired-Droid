package zone.thewired.droid.core.protocol.session

/** Where a tapped link to a profile leads. */
public sealed interface ProfileLinkTarget {
    /** The profile of the account the server knows by [accountId], shown in the app. */
    public data class Account(
        /** The server's id for the account. */
        val accountId: String,
    ) : ProfileLinkTarget

    /** The web page at [url], because the server knows no account there. */
    public data class Web(
        /** The address to open outside the app. */
        val url: String,
    ) : ProfileLinkTarget

    /** Nothing, because resolving failed for [error]. */
    public data class Failed(
        /** Why it failed. */
        val error: SessionError,
    ) : ProfileLinkTarget
}

/**
 * Where a tap on a link to the profile at [url] leads: the account this search resolves it to, else the web
 * page when the server knows no account there, else the failure. With no search (no session) it fails as
 * [SessionError.Unauthorized].
 */
public suspend fun SearchApi?.profileLinkTarget(url: String): ProfileLinkTarget {
    val search = this ?: return ProfileLinkTarget.Failed(SessionError.Unauthorized)
    return when (val outcome = search.resolveAccount(url)) {
        is Outcome.Success -> {
            ProfileLinkTarget.Account(accountId = outcome.value.id)
        }

        is Outcome.Failure -> {
            if (outcome.error == SessionError.NotFound) {
                ProfileLinkTarget.Web(url = url)
            } else {
                ProfileLinkTarget.Failed(error = outcome.error)
            }
        }
    }
}
