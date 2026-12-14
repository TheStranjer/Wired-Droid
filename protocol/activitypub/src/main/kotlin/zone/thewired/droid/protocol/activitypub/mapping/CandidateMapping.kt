package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.protocol.session.CandidateBatch
import zone.thewired.droid.core.protocol.session.RankingCandidate
import zone.thewired.droid.protocol.activitypub.api.entity.CandidateBatchEntity
import zone.thewired.droid.protocol.activitypub.api.entity.CandidateEntity

/** This batch, without the candidates that cannot be scored because their features do not match the names. */
internal fun CandidateBatchEntity.toCandidateBatch(): CandidateBatch =
    CandidateBatch(
        schema = schema,
        featureNames = featureNames,
        candidates =
            candidates
                .asSequence()
                .filter { it.features.size == featureNames.size }
                .map { it.toRankingCandidate() }
                .toList(),
    )

/** This candidate, without the reasons this app does not know. */
private fun CandidateEntity.toRankingCandidate(): RankingCandidate =
    RankingCandidate(
        postId = id,
        features = features,
        serverScore = serverScore,
        isExploration = isExploration,
        reasons = reasons.mapNotNull { it.toConnectedReason() },
    )
