package zone.thewired.droid.core.protocol.session

/**
 * The result of a call on an [AccountSession]: a value or a [SessionError].
 *
 * Calls return outcomes instead of throwing across module boundaries.
 */
public sealed interface Outcome<out T> {
    /** The call worked. */
    public data class Success<out T>(
        /** What the call produced. */
        val value: T,
    ) : Outcome<T>

    /** The call failed. */
    public data class Failure(
        /** Why it failed. */
        val error: SessionError,
    ) : Outcome<Nothing>
}

/** This outcome with its value changed by [transform]; a failure stays as it is. */
public fun <T, R> Outcome<T>.map(transform: (T) -> R): Outcome<R> =
    when (this) {
        is Outcome.Success -> Outcome.Success(transform(value))
        is Outcome.Failure -> this
    }

/** The value of a success, or null for a failure. */
public fun <T> Outcome<T>.valueOrNull(): T? =
    when (this) {
        is Outcome.Success -> value
        is Outcome.Failure -> null
    }
