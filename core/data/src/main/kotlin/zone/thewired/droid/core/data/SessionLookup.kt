package zone.thewired.droid.core.data

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.session.AccountSession

/** The session of the account stored as [storageKey], or null when the key is malformed or has no session. */
public suspend fun SessionProvider.sessionFor(storageKey: String): AccountSession? =
    AccountKey.parse(storageKey)?.let { session(it) }
