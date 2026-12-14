package zone.thewired.droid.core.data.signin

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Detection
import zone.thewired.droid.core.protocol.ProtocolRegistry
import zone.thewired.droid.core.protocol.ServerLimits
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.signin.SignInAccess
import zone.thewired.droid.core.protocol.signin.SignInStart
import zone.thewired.droid.core.protocol.signin.SignedIn

/**
 * Connects detection, the protocols' sign-in flows and the accounts (decision 7): [begin] sends the
 * user to the browser and [complete] turns the address the browser returns to into an account.
 */
public class SignInCoordinator(
    /** Finds the protocol that speaks to a server. */
    private val registry: ProtocolRegistry,
    /** Where the signed-in account is stored. */
    private val accounts: AccountRepository,
    /** Keeps the sign-in while the user is in the browser. */
    private val pending: PendingSignInStore,
    /** The address the browser returns to. */
    private val redirectUri: String,
    /** Keeps the client credentials of each finished sign-in. */
    private val credentials: ClientCredentialsSink = ClientCredentialsSink { _, _ -> },
) {
    /**
     * Detects what [server] speaks and starts signing in with the first protocol that supports it.
     * On success the sign-in is stored and the result carries the address to open in the browser.
     */
    public suspend fun begin(server: ServerAddress): BeginResult {
        val detections = registry.detect(server)
        val supported = detections.filterIsInstance<Detection.Supported>().firstOrNull()
        return if (supported == null) {
            BeginResult.Unsupported(detections.filterIsInstance<Detection.Unsupported>().map { it.reason })
        } else {
            start(supported)
        }
    }

    /** Starts signing in to the server [supported] names, and stores the sign-in. */
    private suspend fun start(supported: Detection.Supported): BeginResult {
        val adapter =
            registry.adapter(supported.protocol) ?: return BeginResult.Failed(SessionError.Unsupported(null))
        val outcome =
            adapter.signIn.start(server = supported.server, redirectUri = redirectUri, access = SignInAccess.Standard)
        return openBrowser(outcome = outcome, capabilities = supported.capabilities, limits = supported.limits)
    }

    /**
     * Starts an admin sign-in for [account], already signed in: the same browser flow as [begin], asking also for
     * the admin scopes. [complete] then replaces the account's token and records what was granted.
     */
    public suspend fun beginAdmin(account: StoredAccount): BeginResult {
        val adapter =
            registry.adapter(account.key.protocol) ?: return BeginResult.Failed(SessionError.Unsupported(null))
        val outcome =
            adapter.signIn.start(server = account.key.server, redirectUri = redirectUri, access = SignInAccess.Admin)
        return openBrowser(outcome = outcome, capabilities = account.capabilities, limits = account.limits)
    }

    /** Stores the sign-in [outcome] started, with [capabilities] and [limits], and says where to send the user. */
    private suspend fun openBrowser(
        outcome: Outcome<SignInStart>,
        capabilities: Capabilities,
        limits: ServerLimits,
    ): BeginResult =
        when (outcome) {
            is Outcome.Success -> {
                pending.save(PendingSignIn(outcome.value.state, capabilities, limits))
                BeginResult.OpenBrowser(outcome.value.authorizeUrl)
            }

            is Outcome.Failure -> {
                BeginResult.Failed(outcome.error)
            }
        }

    /**
     * Finishes the stored sign-in with [callbackUri], the address the browser returned to. A signed-in
     * account is stored and made active. The stored sign-in is forgotten however this ends.
     */
    public suspend fun complete(callbackUri: String): CompleteResult {
        val current = pending.load() ?: return CompleteResult.NothingPending
        try {
            return finish(current, callbackUri)
        } finally {
            withContext(NonCancellable) { pending.clear() }
        }
    }

    /** Hands [callbackUri] to the protocol that began [current] and stores the account it signs in. */
    private suspend fun finish(
        current: PendingSignIn,
        callbackUri: String,
    ): CompleteResult {
        val adapter =
            registry.adapter(current.state.protocol) ?: return CompleteResult.Failed(SessionError.Unsupported(null))
        return when (val outcome = adapter.signIn.finish(current.state, callbackUri)) {
            is Outcome.Success -> {
                val account = outcome.value.toStoredAccount(current)
                accounts.add(account, outcome.value.token)
                outcome.value.clientCredentials?.let { credentials.save(account.key, it) }
                CompleteResult.Done(account)
            }

            is Outcome.Failure -> {
                CompleteResult.Failed(outcome.error)
            }
        }
    }

    /** This sign-in as the account to store, with what was detected when [pending] began. */
    private fun SignedIn.toStoredAccount(pending: PendingSignIn): StoredAccount =
        StoredAccount(
            key = account,
            handle = author.handle,
            displayName = author.displayName,
            avatarUrl = author.avatarUrl,
            capabilities = pending.capabilities,
            limits = pending.limits,
            adminAccess = adminAccess,
        )
}
