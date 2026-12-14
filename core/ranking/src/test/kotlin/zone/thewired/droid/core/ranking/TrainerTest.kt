package zone.thewired.droid.core.ranking

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What [train] learns from a reader's impressions, and when it refuses to. */
class TrainerTest {
    /** The place of `followed` among the features. */
    private val followed = FeatureSchema.NAMES.indexOf("followed")

    /** The features of a post from someone the reader does not follow. */
    private val stranger = List(FeatureSchema.NAMES.size) { 0.0 }

    /** The features of a post from someone the reader follows. */
    private val friend = stranger.mapIndexed { index, value -> if (index == followed) 1.0 else value }

    /** [total] impressions, of which the first [engaged] are followed posts the reader engaged with. */
    private fun impressions(
        total: Int = 300,
        engaged: Int = 60,
    ): List<TrainingRow> =
        List(total) { index ->
            val isEngaged = index < engaged
            TrainingRow(features = if (isEngaged) friend else stranger, serverScore = 0.5, isEngaged = isEngaged)
        }

    @Test
    fun `learns that a feature predicts engagement`() {
        val model = assertNotNull(train(impressions(), 0L))

        assertTrue(model.weights[followed] > 0.5, "weight of followed: ${model.weights[followed]}")
        assertTrue(model.score(friend, 0.5) > model.score(stranger, 0.5))
    }

    @Test
    fun `too few impressions train nothing`() {
        assertNull(train(impressions(total = MIN_ROWS - 1), 0L))
    }

    @Test
    fun `too few engaged impressions train nothing`() {
        assertNull(train(impressions(engaged = MIN_ENGAGED - 1), 0L))
    }

    @Test
    fun `a row of the wrong size trains nothing`() {
        val short = TrainingRow(features = stranger.drop(1), serverScore = 0.5, isEngaged = false)

        assertNull(train(impressions() + short, 0L))
    }

    @Test
    fun `the model records when and on how much it was trained`() {
        val model = assertNotNull(train(impressions(total = MIN_ROWS, engaged = MIN_ENGAGED), 42L))

        assertEquals(FeatureSchema.VERSION, model.schema)
        assertEquals(FeatureSchema.NAMES.size + 1, model.weights.size)
        assertEquals(42L, model.trainedAtMillis)
        assertEquals(MIN_ROWS, model.rows)
    }
}
