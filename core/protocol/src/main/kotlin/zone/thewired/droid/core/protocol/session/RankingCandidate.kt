package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.ConnectedReason

/** One post the server offers for ranking on the phone, with what it knows about it. */
public data class RankingCandidate(
    /** The post's id on the reader's server. */
    val postId: String,
    /** The ranking features, in the order of [CandidateBatch.featureNames]. */
    val features: List<Double>,
    /** The server's own score for the post. */
    val serverScore: Double,
    /** Whether the server picked it to show the reader something new; its place is kept. */
    val isExploration: Boolean,
    /** Why the server picked it, in its order. */
    val reasons: List<ConnectedReason>,
)
