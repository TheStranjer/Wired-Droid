package zone.thewired.droid.core.protocol.session

/** How much each signal counts when the server ranks the reader's Connected timeline; the defaults are the server's. */
public data class ConnectedWeights(
    /** How much the reader's history with an author counts, 0.0 to 3.0. */
    val affinity: Double = 1.0,
    /** How much engagement by accounts the reader follows counts, 0.0 to 3.0. */
    val socialProof: Double = 1.0,
    /** How much fast-rising engagement counts, 0.0 to 3.0. */
    val velocity: Double = 1.0,
    /** How much the reader's followed and used tags count, 0.0 to 3.0. */
    val tagAffinity: Double = 1.0,
    /** How much replies and quotes count as engagement, 0.0 to 3.0. */
    val replies: Double = 1.0,
    /** The share of posts picked to show the reader something new, 0.0 to 0.5. */
    val exploration: Double = 0.2,
    /** How much posts by accounts the reader does not follow count, 0.0 to 1.0. */
    val outOfNetwork: Double = 0.7,
    /** How much likeness of a post's text to what the reader liked counts, 0.0 to 3.0. */
    val content: Double = 1.0,
    /** How much likeness of a post's images to what the reader liked counts, 0.0 to 3.0. */
    val visual: Double = 1.0,
)
