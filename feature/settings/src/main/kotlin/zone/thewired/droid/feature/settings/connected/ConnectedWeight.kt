package zone.thewired.droid.feature.settings.connected

import androidx.annotation.StringRes
import zone.thewired.droid.core.protocol.session.ConnectedWeights
import zone.thewired.droid.feature.settings.R

/** The most a signal weight may be. */
private const val MAX_SIGNAL = 3f

/** Slider stops between 0 and [MAX_SIGNAL], one per 0.1. */
private const val SIGNAL_STEPS = 29

/** The most the exploration share may be. */
private const val MAX_EXPLORATION = 0.5f

/** Slider stops between 0 and [MAX_EXPLORATION], one per 0.05. */
private const val EXPLORATION_STEPS = 9

/** The most the weight of accounts the reader does not follow may be. */
private const val MAX_OUT_OF_NETWORK = 1f

/** Slider stops between 0 and [MAX_OUT_OF_NETWORK], one per 0.05. */
private const val OUT_OF_NETWORK_STEPS = 19

/** One weight of the Connected ranking, as a slider: its label, its range from 0 and its stops. */
public enum class ConnectedWeight(
    /** What the slider is called. */
    @param:StringRes public val label: Int,
    /** The highest value. */
    public val max: Float,
    /** How many stops lie between 0 and [max]. */
    public val steps: Int,
    /** Whether the value is a share shown as a percentage, rather than a multiplier. */
    public val isShare: Boolean,
    /** Reads this weight from a set of weights. */
    internal val read: (ConnectedWeights) -> Double,
    /** Gives a set of weights with this weight changed. */
    internal val write: (ConnectedWeights, Double) -> ConnectedWeights,
) {
    /** How much the reader's history with an author counts. */
    Affinity(
        label = R.string.connected_weight_affinity,
        max = MAX_SIGNAL,
        steps = SIGNAL_STEPS,
        isShare = false,
        read = { it.affinity },
        write = { weights, value -> weights.copy(affinity = value) },
    ),

    /** How much engagement by followed accounts counts. */
    SocialProof(
        label = R.string.connected_weight_social_proof,
        max = MAX_SIGNAL,
        steps = SIGNAL_STEPS,
        isShare = false,
        read = { it.socialProof },
        write = { weights, value -> weights.copy(socialProof = value) },
    ),

    /** How much fast-rising engagement counts. */
    Velocity(
        label = R.string.connected_weight_velocity,
        max = MAX_SIGNAL,
        steps = SIGNAL_STEPS,
        isShare = false,
        read = { it.velocity },
        write = { weights, value -> weights.copy(velocity = value) },
    ),

    /** How much followed and used tags count. */
    TagAffinity(
        label = R.string.connected_weight_tag_affinity,
        max = MAX_SIGNAL,
        steps = SIGNAL_STEPS,
        isShare = false,
        read = { it.tagAffinity },
        write = { weights, value -> weights.copy(tagAffinity = value) },
    ),

    /** How much replies and quotes count as engagement. */
    Replies(
        label = R.string.connected_weight_replies,
        max = MAX_SIGNAL,
        steps = SIGNAL_STEPS,
        isShare = false,
        read = { it.replies },
        write = { weights, value -> weights.copy(replies = value) },
    ),

    /** The share of posts picked to show the reader something new. */
    Exploration(
        label = R.string.connected_weight_exploration,
        max = MAX_EXPLORATION,
        steps = EXPLORATION_STEPS,
        isShare = true,
        read = { it.exploration },
        write = { weights, value -> weights.copy(exploration = value) },
    ),

    /** How much posts by accounts the reader does not follow count. */
    OutOfNetwork(
        label = R.string.connected_weight_out_of_network,
        max = MAX_OUT_OF_NETWORK,
        steps = OUT_OF_NETWORK_STEPS,
        isShare = false,
        read = { it.outOfNetwork },
        write = { weights, value -> weights.copy(outOfNetwork = value) },
    ),

    /** How much likeness of a post's text to what the reader liked counts. */
    Content(
        label = R.string.connected_weight_content,
        max = MAX_SIGNAL,
        steps = SIGNAL_STEPS,
        isShare = false,
        read = { it.content },
        write = { weights, value -> weights.copy(content = value) },
    ),

    /** How much likeness of a post's images to what the reader liked counts. */
    Visual(
        label = R.string.connected_weight_visual,
        max = MAX_SIGNAL,
        steps = SIGNAL_STEPS,
        isShare = false,
        read = { it.visual },
        write = { weights, value -> weights.copy(visual = value) },
    ),
}

/** The value of [weight] in these weights. */
public fun ConnectedWeights.weightOf(weight: ConnectedWeight): Double = weight.read(this)

/** These weights with [weight] set to [value]. */
public fun ConnectedWeights.withWeight(
    weight: ConnectedWeight,
    value: Double,
): ConnectedWeights = weight.write(this, value)
