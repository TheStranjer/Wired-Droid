package zone.thewired.droid.core.protocol.admin

/** The learned ranking: whether it is on, the model in use and the last training. */
public data class LearningStatus(
    /** Whether the learned ranking is switched on. */
    val isEnabled: Boolean,
    /** The model in use, or null when there is none. */
    val activeModel: TrainedModel?,
    /** The last training, or null when none ran. */
    val lastTraining: TrainedModel?,
)
