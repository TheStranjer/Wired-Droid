package zone.thewired.droid.core.ranking

import zone.thewired.droid.core.protocol.session.RankingCandidate

/**
 * [candidates] in the order to show them: ranked by [model] where it can score them, else the server's order.
 * Exploration candidates keep the place the server gave them; the others fill the remaining places by score.
 */
public fun rank(
    candidates: List<RankingCandidate>,
    model: PersonalModel?,
): List<RankingCandidate> {
    if (model == null || model.schema != FeatureSchema.VERSION) return candidates
    val ranked =
        candidates
            .filterNot { it.isExploration }
            .sortedByDescending { model.scoreOf(it) }
            .iterator()
    return candidates.map { if (it.isExploration) it else ranked.next() }
}

/** This model's score for [candidate]; the server's, kept within 0 to 1, when its features are the wrong size. */
private fun PersonalModel.scoreOf(candidate: RankingCandidate): Double =
    if (candidate.features.size == FeatureSchema.NAMES.size) {
        score(features = candidate.features, serverScore = candidate.serverScore)
    } else {
        candidate.serverScore.coerceIn(minimumValue = 0.0, maximumValue = 1.0)
    }
