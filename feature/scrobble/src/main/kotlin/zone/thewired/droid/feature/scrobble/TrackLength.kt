package zone.thewired.droid.feature.scrobble

/** Milliseconds in a second. */
private const val MILLIS_PER_SECOND = 1_000L

/** Seconds in a minute, and minutes in an hour. */
private const val SIXTY = 60L

/** Seconds in an hour. */
private const val SECONDS_PER_HOUR = 3_600L

/** The most parts a typed length has: hours, minutes and seconds. */
private const val MAX_PARTS = 3

/** [millis] as `m:ss`, or `h:mm:ss` from an hour up. */
internal fun formatLength(millis: Long): String {
    val total = millis / MILLIS_PER_SECOND
    val hours = total / SECONDS_PER_HOUR
    val minutes = total % SECONDS_PER_HOUR / SIXTY
    val seconds = twoDigits(total % SIXTY)
    return if (hours > 0) "$hours:${twoDigits(minutes)}:$seconds" else "$minutes:$seconds"
}

/**
 * The length typed as `ss`, `m:ss` or `h:mm:ss` (seconds below 60 after a colon), in milliseconds; null when
 * blank or not one of those.
 */
internal fun parseLength(text: String): Long? {
    val parts = text.trim().split(':')
    val numbers = parts.mapNotNull { part -> part.takeIf { it.all(Char::isDigit) }?.toLongOrNull() }
    val isReadable = parts.size <= MAX_PARTS && numbers.size == parts.size && numbers.drop(1).all { it < SIXTY }
    return if (isReadable) toMillis(numbers) else null
}

/** The [parts] of a length, largest unit first and seconds last, in milliseconds. */
private fun toMillis(parts: List<Long>): Long = parts.reduce { total, part -> total * SIXTY + part } * MILLIS_PER_SECOND

/** The shortest length the form accepts; anything shorter would be read as seconds. */
private const val MIN_LENGTH_MILLIS = 10_000L

/** Whether [text] is blank or a length [parseLength] reads that is at least ten seconds. */
internal fun isValidLength(text: String): Boolean =
    text.isBlank() || parseLength(text)?.let { it >= MIN_LENGTH_MILLIS } == true

/** [number] with at least two digits. */
private fun twoDigits(number: Long): String = number.toString().padStart(length = 2, padChar = '0')
