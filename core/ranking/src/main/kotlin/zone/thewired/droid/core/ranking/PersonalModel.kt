package zone.thewired.droid.core.ranking

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.math.exp

/** A reader's own ranking model: one weight per input (the features, then the server's score) and a bias. */
@Serializable
public data class PersonalModel(
    /** The feature schema it was trained on. */
    val schema: Int,
    /** The weights, one per feature and one for the server's score, in that order. */
    val weights: List<Double>,
    /** The bias. */
    val bias: Double,
    /** When it was trained, in milliseconds since the epoch. */
    @SerialName("trained_at") val trainedAtMillis: Long,
    /** How many impressions it was trained on. */
    val rows: Int,
)

/** How likely the reader is to engage with a post with [features] and the server's [serverScore], 0 to 1. */
public fun PersonalModel.score(
    features: List<Double>,
    serverScore: Double,
): Double = probability(features + serverScore)

/** How likely the reader is to engage with a post with these [inputs], one per weight. */
internal fun PersonalModel.probability(inputs: List<Double>): Double =
    sigmoid(bias + inputs.zip(weights) { x, w -> x * w }.sum())

/** The logistic function. */
internal fun sigmoid(x: Double): Double = 1.0 / (1.0 + exp(-x))
