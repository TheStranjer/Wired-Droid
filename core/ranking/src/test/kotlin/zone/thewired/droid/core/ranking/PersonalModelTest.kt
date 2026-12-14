package zone.thewired.droid.core.ranking

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** How a [PersonalModel] scores a post and is written down. */
class PersonalModelTest {
    /** A model that has learned nothing. */
    private val zeros =
        PersonalModel(
            schema = FeatureSchema.VERSION,
            weights = List(FeatureSchema.NAMES.size + 1) { 0.0 },
            bias = 0.0,
            trainedAtMillis = 1_000L,
            rows = 200,
        )

    /** A post with none of the features. */
    private val none = List(FeatureSchema.NAMES.size) { 0.0 }

    /** A post with only the first feature. */
    private val first = listOf(1.0) + none.drop(1)

    @Test
    fun `a model of zeros scores one half`() {
        assertEquals(0.5, zeros.score(first, 0.8))
    }

    @Test
    fun `a positive weight raises the score of a post with that feature`() {
        val model = zeros.copy(weights = listOf(2.0) + zeros.weights.drop(1))

        assertTrue(model.score(first, 0.0) > model.score(none, 0.0))
    }

    @Test
    fun `round-trips through JSON with trained_at`() {
        val json = Json.encodeToString(zeros)

        assertContains(json, """"trained_at":""")
        assertEquals(zeros, Json.decodeFromString<PersonalModel>(json))
    }
}
