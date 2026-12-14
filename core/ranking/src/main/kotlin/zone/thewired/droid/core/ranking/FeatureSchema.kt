package zone.thewired.droid.core.ranking

import zone.thewired.droid.core.protocol.session.CandidateBatch

/** The feature schema this module understands. */
public object FeatureSchema {
    /** Its version, as the server numbers it. */
    public const val VERSION: Int = 1

    /** Its feature names, in order. */
    public val NAMES: List<String> =
        listOf(
            "affinity",
            "social_proof",
            "velocity",
            "tag_affinity",
            "text_similarity",
            "image_similarity",
            "followed",
            "two_hop",
            "new_author",
            "age",
        )
}

/** Whether a batch with these names and [schema] can be scored by a model of this module. */
public fun CandidateBatch.isScorable(): Boolean = schema == FeatureSchema.VERSION && featureNames == FeatureSchema.NAMES
