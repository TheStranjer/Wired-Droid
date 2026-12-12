package zone.thewired.droid.shell

import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.admin.StaffRole
import zone.thewired.droid.core.protocol.admin.isStaffOnly
import zone.thewired.droid.core.protocol.session.Outcome
import javax.inject.Inject

/** The name this class writes its log lines under. */
private const val LOG_TAG = "AccountStaffRoles"

/** Loads what an account may do as staff on its server, for the shell. */
class AccountStaffRoles
    @Inject
    constructor(
        /** Opens the account's session. */
        private val sessions: SessionProvider,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
    ) {
        /**
         * The staff role of [account]: none without a staff-only capability (no request is made then), without a
         * session, or when the server refuses or fails the call.
         */
        suspend fun load(account: StoredAccount): StaffRole {
            if (account.capabilities.features.none { it.isStaffOnly }) return StaffRole.NONE
            val session = sessions.session(account.key)
            if (session == null) {
                breadcrumb("staff role failed: no session for ${account.key.server.origin}")
                return StaffRole.NONE
            }
            return when (val outcome = session.admin.role()) {
                is Outcome.Success -> {
                    breadcrumb("staff role: ${outcome.value.permissions.size} permissions")
                    outcome.value
                }

                is Outcome.Failure -> {
                    breadcrumb("staff role failed: ${outcome.error}")
                    StaffRole.NONE
                }
            }
        }

        /** Writes one step to the log. */
        private fun breadcrumb(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
