package zone.thewired.droid.core.update

/** Matches one `sha256sum` line: a hash, a space, a space or `*` (binary mode), then the file name. */
private val SUM_LINE = Regex("""(\S+) [ *](.+)""")

/** Matches exactly the 64 hex digits of a SHA-256 hash. */
private val SHA256_HASH = Regex("[0-9a-fA-F]{64}")

/**
 * The lowercase SHA-256 hash that the `sha256sum`-style file [sums] lists for
 * [fileName], or null when no line names it or its hash isn't 64 hex digits.
 */
public fun checksumOf(
    sums: String,
    fileName: String,
): String? {
    val hash =
        sums
            .lineSequence()
            .mapNotNull { line -> SUM_LINE.matchEntire(line.trimEnd()) }
            .filter { match -> match.groupValues[2] == fileName }
            .map { match -> match.groupValues[1] }
            .firstOrNull()
    return hash?.takeIf { SHA256_HASH.matches(it) }?.lowercase()
}
