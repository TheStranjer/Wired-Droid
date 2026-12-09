package zone.thewired.droid.core.update

/** A release's display [name] (`1.2.3`) and the integer [code] it maps to for version comparison. */
public data class ReleaseVersion(
    val name: String,
    val code: Int,
)

/** Matches `v1.2.3` or `1.2.3`, each part being one to three digits. */
private val TAG_PATTERN = Regex("""v?([0-9]{1,3})\.([0-9]{1,3})\.([0-9]{1,3})""")

/** The multiplier that puts the major part above the minor and patch parts in a version code. */
private const val MAJOR_STEP: Int = 1_000_000

/** The multiplier that puts the minor part above the patch part in a version code. */
private const val MINOR_STEP: Int = 1_000

/**
 * The version a release [tag] such as `v1.2.3` stands for, with the code
 * `major * 1_000_000 + minor * 1_000 + patch`, or null when the tag isn't
 * exactly three numeric parts of at most 999 each.
 */
public fun releaseVersionOf(tag: String): ReleaseVersion? {
    val match = TAG_PATTERN.matchEntire(tag) ?: return null
    val (major, minor, patch) = match.destructured
    return ReleaseVersion(
        name = "$major.$minor.$patch",
        code = major.toInt() * MAJOR_STEP + minor.toInt() * MINOR_STEP + patch.toInt(),
    )
}
