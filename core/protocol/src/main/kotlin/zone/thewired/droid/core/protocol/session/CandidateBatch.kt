package zone.thewired.droid.core.protocol.session

/** A batch of candidates for ranking on the phone, best first by the server's ranking. */
public data class CandidateBatch(
    /** The version of the feature schema. */
    val schema: Int,
    /** The names of the features, in order. */
    val featureNames: List<String>,
    /** The candidates. */
    val candidates: List<RankingCandidate>,
)
