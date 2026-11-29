package zone.thewired.droid.protocol.activitypub

/**
 * The numeric part of a server's version string: `1.0.0 (compatible;
 * Pleroma 2.10.2)`, `5.0.0-rc.2` and `2.11.1-217-gaea24a97-develop` read as
 * 1.0.0, 5.0.0 and 2.11.1. Pre-release suffixes are ignored, so a release
 * candidate counts as its release.
 */
internal data class SoftwareVersion(
    /** The major version. */
    val major: Int,
    /** The minor version. */
    val minor: Int,
    /** The patch version; 0 when the string has none. */
    val patch: Int,
) : Comparable<SoftwareVersion> {
    override fun compareTo(other: SoftwareVersion): Int = ORDER.compare(this, other)

    override fun toString(): String = "$major.$minor.$patch"

    companion object {
        private val ORDER = compareBy<SoftwareVersion>({ it.major }, { it.minor }, { it.patch })
        private val LEADING = Regex("""^(\d+)\.(\d+)(?:\.(\d+))?""")

        /** The version at the start of [text], or null when it does not start with one. */
        fun parse(text: String): SoftwareVersion? {
            val match = LEADING.find(text.trim()) ?: return null
            val (major, minor, patch) = match.destructured
            return SoftwareVersion(major = major.toInt(), minor = minor.toInt(), patch = patch.toIntOrNull() ?: 0)
        }
    }
}
