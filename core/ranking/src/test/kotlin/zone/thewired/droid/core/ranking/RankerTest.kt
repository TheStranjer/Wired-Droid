package zone.thewired.droid.core.ranking

import zone.thewired.droid.core.protocol.session.RankingCandidate
import kotlin.test.Test
import kotlin.test.assertEquals

/** The order [rank] shows candidates in. */
class RankerTest {
    /** A model that only cares about the first feature. */
    private val model =
        PersonalModel(
            schema = FeatureSchema.VERSION,
            weights = listOf(4.0) + List(FeatureSchema.NAMES.size) { 0.0 },
            bias = 0.0,
            trainedAtMillis = 0L,
            rows = MIN_ROWS,
        )

    /** Candidates in the server's order, the best by [model] last. */
    private val rising = listOf(candidate("low", -1.0), candidate("mid", 0.0), candidate("high", 1.0))

    /** A candidate called [id] whose first feature is [first] and the rest 0. */
    private fun candidate(
        id: String,
        first: Double,
        isExploration: Boolean = false,
    ): RankingCandidate =
        RankingCandidate(
            postId = id,
            features = listOf(first) + List(FeatureSchema.NAMES.size - 1) { 0.0 },
            serverScore = 0.5,
            isExploration = isExploration,
            reasons = emptyList(),
        )

    /** The ids of [candidates] as [by] ranks them. */
    private fun order(
        candidates: List<RankingCandidate>,
        by: PersonalModel? = model,
    ): List<String> = rank(candidates, by).map { it.postId }

    @Test
    fun `without a model the server's order stands`() {
        assertEquals(listOf("low", "mid", "high"), order(rising, by = null))
    }

    @Test
    fun `a model from another schema keeps the server's order`() {
        assertEquals(listOf("low", "mid", "high"), order(rising, by = model.copy(schema = 2)))
    }

    @Test
    fun `ranks by the model's score`() {
        assertEquals(listOf("high", "mid", "low"), order(rising))
    }

    @Test
    fun `exploration candidates keep their place`() {
        val candidates =
            listOf(
                candidate("low", -1.0),
                candidate("explore", -1.0, isExploration = true),
                candidate("mid", 0.0),
                candidate("high", 1.0),
            )

        assertEquals(listOf("high", "explore", "mid", "low"), order(candidates))
    }

    @Test
    fun `ties keep the server's order`() {
        val candidates = listOf(candidate("low", -1.0), candidate("first", 1.0), candidate("second", 1.0))

        assertEquals(listOf("first", "second", "low"), order(candidates))
    }

    @Test
    fun `a candidate with the wrong number of features falls back to the server's score`() {
        val odd = candidate("odd", 0.0).copy(features = listOf(1.0), serverScore = 7.0)

        assertEquals(listOf("odd", "high", "mid", "low"), order(rising + odd))
    }
}
