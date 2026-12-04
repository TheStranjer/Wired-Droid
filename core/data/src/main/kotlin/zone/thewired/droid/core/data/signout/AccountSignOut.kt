package zone.thewired.droid.core.data.signout

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.sync.ApplicationScope
import zone.thewired.droid.core.datastore.TokenStore
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.ProtocolRegistry
import zone.thewired.droid.core.protocol.session.Outcome
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** The name this class writes its log lines under. */
private const val LOG_TAG = "AccountSignOut"

/** How long each server step of a sign-out may take before it is given up. */
private val STEP_TIMEOUT: Duration = 10.seconds

/**
 * Signs an account out: runs every [SignOutStep], asks the server to revoke the token, then forgets the account
 * and its secrets. It runs in the app's scope, so leaving the screen does not stop it halfway, and a step that
 * fails or takes too long never keeps the account.
 */
@Singleton
public class AccountSignOut
    @Inject
    constructor(
        /** Forgets the account. */
        private val accounts: AccountRepository,
        /** Opens the account's session for the steps. */
        private val sessions: SessionProvider,
        /** Holds the token and the client credentials to revoke. */
        private val tokens: TokenStore,
        /** Finds the protocol that revokes the token. */
        private val registry: ProtocolRegistry,
        /** The work other modules do first. */
        private val steps: Set<@JvmSuppressWildcards SignOutStep>,
        /** The scope the sign-out runs in. */
        @param:ApplicationScope private val scope: CoroutineScope,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
    ) {
        /** Starts signing [account] out and returns the work, so a caller can wait for it. */
        public fun signOut(account: AccountKey): Job =
            scope.launch {
                debug("sign out requested: ${account.server.origin}")
                val session = sessions.session(account)
                steps.forEach { step ->
                    withTimeoutOrNull(STEP_TIMEOUT) { step.beforeSignOut(account, session) }
                        ?: debug("a sign-out step timed out")
                }
                revoke(account)
                accounts.remove(account)
                debug("signed out: ${account.server.origin}")
            }

        /** Asks the account's server to revoke its token, when there is one; the outcome is only logged. */
        private suspend fun revoke(account: AccountKey) {
            val token = tokens.load(account) ?: return debug("no token to revoke")
            val flow = registry.adapter(account.protocol)?.signIn ?: return debug("no protocol to revoke with")
            val credentials = tokens.loadClientCredentials(account)
            val outcome =
                withTimeoutOrNull(STEP_TIMEOUT) {
                    flow.revoke(server = account.server, token = token, clientCredentials = credentials)
                }
            debug(
                when (outcome) {
                    null -> "revoke timed out"
                    is Outcome.Success -> "token revoked"
                    is Outcome.Failure -> "revoke failed: ${outcome.error::class.simpleName.orEmpty()}"
                },
            )
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
