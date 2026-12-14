package zone.thewired.droid.protocol.activitypub.admin.wired

import zone.thewired.droid.core.protocol.admin.ConnectedStatus
import zone.thewired.droid.core.protocol.admin.EmbeddingRun
import zone.thewired.droid.core.protocol.admin.EmbeddingStatus
import zone.thewired.droid.core.protocol.admin.LearningStatus
import zone.thewired.droid.core.protocol.admin.TrainedModel
import zone.thewired.droid.protocol.activitypub.mapping.parseInstantOrNull

/** This report in the app's own shape. */
internal fun ConnectedStatusEntity.toConnectedStatus(): ConnectedStatus =
    ConnectedStatus(
        mode = mode,
        text = text.toEmbeddingStatus(),
        image = image.toEmbeddingStatus(),
        learning = learning?.toLearningStatus(),
        followsFromConnected = discovery?.followsFromConnected30d,
    )

/** This embedding model's state in the app's own shape. */
private fun EmbeddingStatusEntity.toEmbeddingStatus(): EmbeddingStatus =
    EmbeddingStatus(
        isConfigured = isConfigured,
        isEnabled = isEnabled,
        model = model,
        embedded = embedded,
        lastRun = lastRun?.toEmbeddingRun(),
    )

/** This run in the app's own shape, or null when its time does not parse. */
private fun EmbeddingRunEntity.toEmbeddingRun(): EmbeddingRun? {
    val time = parseInstantOrNull(ranAt) ?: return null
    return EmbeddingRun(
        ranAt = time,
        embedded = embedded,
        millis = millis,
        peakMemoryKb = peakRssKb,
        error = error,
    )
}

/** This learned ranking's state in the app's own shape. */
private fun LearningStatusEntity.toLearningStatus(): LearningStatus =
    LearningStatus(
        isEnabled = isEnabled,
        activeModel = activeModel?.toTrainedModel(),
        lastTraining = lastTraining?.toTrainedModel(),
    )

/** This model in the app's own shape, or null when its time does not parse. */
private fun TrainedModelEntity.toTrainedModel(): TrainedModel? {
    val time = parseInstantOrNull(trainedAt) ?: return null
    return TrainedModel(
        trainedAt = time,
        rows = rows,
        aucModel = aucModel,
        aucBaseline = aucBaseline,
        isActivated = isActivated,
    )
}
