package zone.thewired.droid.protocol.activitypub.admin

import zone.thewired.droid.core.protocol.session.Outcome

/** What [next] answers once this call has succeeded; this call's failure otherwise. */
internal suspend fun <T> Outcome<*>.andThen(next: suspend () -> Outcome<T>): Outcome<T> =
    when (this) {
        is Outcome.Success -> next()
        is Outcome.Failure -> this
    }
