package zone.thewired.droid.feature.admin.connected

import zone.thewired.droid.core.protocol.admin.ConnectedStatus
import zone.thewired.droid.core.protocol.admin.EmbeddingRun
import zone.thewired.droid.core.protocol.admin.EmbeddingStatus
import zone.thewired.droid.core.protocol.admin.TrainedModel
import zone.thewired.droid.core.testing.AdminSamples
import kotlin.time.Instant

/** What the Connected status tests share. */
internal object ConnectedStatusFixtures {
    /** An image model whose last run failed, on a server that did not measure its memory. */
    private val failedImage: EmbeddingStatus =
        EmbeddingStatus(
            isConfigured = true,
            isEnabled = false,
            model = "c41d8e2b9a7f5530",
            embedded = 77,
            lastRun =
                EmbeddingRun(
                    ranAt = Instant.parse("2026-12-13T11:30:00Z"),
                    embedded = 3,
                    millis = 45,
                    peakMemoryKb = null,
                    error = "out of memory",
                ),
        )

    /** A training that did not beat the hand-tuned ranking well enough to be used. */
    private val rejected: TrainedModel =
        TrainedModel(
            trainedAt = Instant.parse("2026-12-13T03:00:00Z"),
            rows = 5003,
            aucModel = 0.64,
            aucBaseline = 0.67,
            isActivated = false,
        )

    /** A report with every block: the sample one, with a failed image run and a training that was not activated. */
    val full: ConnectedStatus =
        AdminSamples.connectedStatus().let { sample ->
            sample.copy(image = failedImage, learning = sample.learning?.copy(lastTraining = rejected))
        }

    /** A report from a server before learning: no learning, no follows and no image run. */
    val early: ConnectedStatus =
        AdminSamples.connectedStatus().copy(learning = null, followsFromConnected = null)
}
