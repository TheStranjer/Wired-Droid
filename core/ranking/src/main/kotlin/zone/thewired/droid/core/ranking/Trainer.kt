package zone.thewired.droid.core.ranking

/** The fewest impressions a model is trained on. */
public const val MIN_ROWS: Int = 200

/** The fewest engaged impressions a model is trained on. */
public const val MIN_ENGAGED: Int = 10

/** Passes over the impressions. */
private const val EPOCHS = 300

/** The step size. */
private const val LEARNING_RATE = 0.1

/** How hard large weights are pulled back to 0. */
private const val L2 = 0.1

/**
 * A model trained on [rows] by full-batch gradient descent on the logistic loss with L2, at [nowMillis]; null when
 * there are fewer than [MIN_ROWS] rows or fewer than [MIN_ENGAGED] engaged ones, or a row has the wrong size.
 */
public fun train(
    rows: List<TrainingRow>,
    nowMillis: Long,
): PersonalModel? {
    if (rows.size < MIN_ROWS || rows.count { it.isEngaged } < MIN_ENGAGED) return null
    if (rows.any { it.features.size != FeatureSchema.NAMES.size }) return null
    val inputs = rows.map { it.features + it.serverScore }
    val targets = rows.map { if (it.isEngaged) 1.0 else 0.0 }
    var model =
        PersonalModel(
            schema = FeatureSchema.VERSION,
            weights = List(FeatureSchema.NAMES.size + 1) { 0.0 },
            bias = 0.0,
            trainedAtMillis = nowMillis,
            rows = rows.size,
        )
    repeat(EPOCHS) { model = model.step(inputs = inputs, targets = targets) }
    return model
}

/** This model after one pass of gradient descent over [inputs], each aiming for its one of [targets]. */
private fun PersonalModel.step(
    inputs: List<List<Double>>,
    targets: List<Double>,
): PersonalModel {
    val errors = inputs.indices.map { i -> probability(inputs[i]) - targets[i] }
    val stepped =
        weights.indices.map { j ->
            val gradient = inputs.indices.sumOf { i -> errors[i] * inputs[i][j] } / inputs.size + L2 * weights[j]
            weights[j] - LEARNING_RATE * gradient
        }
    return copy(weights = stepped, bias = bias - LEARNING_RATE * errors.average())
}
