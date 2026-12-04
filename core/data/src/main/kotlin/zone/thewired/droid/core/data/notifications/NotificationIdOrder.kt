package zone.thewired.droid.core.data.notifications

/**
 * Orders notification ids from oldest to newest. Servers hand out ids that grow with time, either as decimal
 * numbers, which compare by value, or as fixed-width strings, which compare by length and then character by
 * character.
 */
public object NotificationIdOrder : Comparator<String> {
    /** Negative when [a] is older than [b], positive when it is newer, zero when they are the same. */
    override fun compare(
        a: String,
        b: String,
    ): Int {
        val left = a.toBigIntegerOrNull()
        val right = b.toBigIntegerOrNull()
        return when {
            left != null && right != null -> left.compareTo(right)
            a.length != b.length -> a.length.compareTo(b.length)
            else -> a.compareTo(b)
        }
    }
}
