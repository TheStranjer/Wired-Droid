package zone.thewired.droid.core.push

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.sync.ApplicationScope
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PushSubscription
import javax.inject.Inject

/** The name this class writes its log lines under. */
private const val LOG_TAG = "PushEvents"

/**
 * Handles what the UnifiedPush distributor reports (decision 14): new endpoints are subscribed
 * with the account's server, every message makes the account's new notifications be fetched and
 * shown, and failures reach the registrar. The instance of every event is the storage key of an
 * account.
 */
public class PushEvents
    @Inject
    constructor(
        /** Reports failures to the settings screen. */
        private val registrar: PushRegistrar,
        /** Opens the session of an account. */
        private val sessions: SessionProvider,
        /** Shows the notifications a message announces. */
        private val catchUp: PushCatchUp,
        /** Holds the processor awake until a message is handled. */
        private val keepAwake: KeepAwake,
        /** The scope the work runs in. */
        @param:ApplicationScope private val scope: CoroutineScope,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
    ) {
        /** Subscribes the endpoint [url] of the account [instance], unless its keys are missing. */
        public fun onNewEndpoint(
            url: String,
            publicKey: String?,
            authSecret: String?,
            instance: String,
        ) {
            val key = AccountKey.parse(instance) ?: return
            if (publicKey == null || authSecret == null) {
                registrar.markFailed("no keys")
                debug("endpoint without keys")
                return
            }
            scope.launch {
                subscribe(key, PushSubscription(endpoint = url, publicKey = publicKey, authSecret = authSecret))
            }
        }

        /**
         * Takes the push message [content] as a sign that the account [instance] has news, and shows
         * it. The content is not read: several servers encrypt it in a way the connector cannot undo.
         */
        public fun onMessage(
            content: ByteArray,
            instance: String,
        ) {
            val key = AccountKey.parse(instance) ?: return
            // Before launching: the connector lets go of its own wake lock when this call returns.
            keepAwake.acquire()
            debug("message arrived (${content.size} bytes)")
            scope.launch {
                try {
                    catchUp.catchUp(key)
                } finally {
                    keepAwake.release()
                }
            }
        }

        /** Shows that registering with the distributor failed, for [reason]. */
        public fun onRegistrationFailed(
            reason: String,
            instance: String,
        ) {
            registrar.markFailed(reason)
            debug("registration failed for $instance: $reason")
        }

        /** Removes the server's subscription of the account [instance], after the distributor dropped it. */
        public fun onUnregistered(instance: String) {
            val key = AccountKey.parse(instance) ?: return
            scope.launch {
                // The outcome is ignored: the server forgets subscriptions that are dead.
                val _ = sessions.session(key)?.run { push.unsubscribe() }
                debug("unregistered")
            }
        }

        /** Subscribes [subscription] on the session of [key]. */
        private suspend fun subscribe(
            key: AccountKey,
            subscription: PushSubscription,
        ) {
            val session = sessions.session(key)
            if (session == null) {
                debug("no session for ${key.storageKey}")
                return
            }
            when (val outcome = session.push.subscribe(subscription)) {
                is Outcome.Success -> debug("subscribed")
                is Outcome.Failure -> registrar.markFailed(outcome.error.toString())
            }
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
