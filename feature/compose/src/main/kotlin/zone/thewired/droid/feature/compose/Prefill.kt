package zone.thewired.droid.feature.compose

/** What the composer wrote into the draft by itself, such as the mentions of a reply. */
internal data class Prefill(
    /** The text it wrote. */
    val text: String = "",
    /** The content warning it wrote. */
    val spoilerText: String = "",
)
