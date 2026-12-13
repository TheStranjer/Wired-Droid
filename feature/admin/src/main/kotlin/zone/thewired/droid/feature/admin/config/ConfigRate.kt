package zone.thewired.droid.feature.admin.config

import zone.thewired.droid.core.protocol.admin.ConfigValue

/** One rate limit: at most [requests] requests every [windowMillis]. */
internal data class RateLimit(
    /** The length of the window, in milliseconds. */
    val windowMillis: Long,
    /** How many requests the window allows. */
    val requests: Long,
)

/** A rate setting: unlimited when [everyone] is null; [signedIn] set when signed-in users have their own limit. */
internal data class ConfigRate(
    /** The limit of everyone, or of the signed out when [signedIn] is set; null for no limit. */
    val everyone: RateLimit?,
    /** The limit of signed-in users, when they have their own. */
    val signedIn: RateLimit? = null,
)

/** The value the server reads this rate from: Empty, one Tuple, or Items of the signed-out and signed-in Tuples. */
internal fun ConfigRate.toValue(): ConfigValue {
    val first = everyone?.toTuple() ?: return ConfigValue.Empty
    return signedIn?.let { ConfigValue.Items(listOf(first, it.toTuple())) } ?: first
}

/** This limit as the server's window and request count. */
private fun RateLimit.toTuple(): ConfigValue =
    ConfigValue.Tuple(listOf(ConfigValue.Whole(windowMillis), ConfigValue.Whole(requests)))

/** The limit this Tuple (or list) of a window and a request count spells, or null when it spells none. */
internal fun ConfigValue.limitOrNull(): RateLimit? {
    val members = (this as? ConfigValue.Tuple)?.items ?: (this as? ConfigValue.Items)?.items ?: return null
    if (members.size != 2) return null
    val window = members.first().wholeOrNull() ?: return null
    val requests = members.last().wholeOrNull() ?: return null
    return RateLimit(windowMillis = window, requests = requests)
}

/** The rate this list spells: one limit written as a list, or the signed-out and signed-in limits; else null. */
internal fun ConfigValue.Items.listedRateOrNull(): ConfigRate? =
    limitOrNull()?.let { ConfigRate(everyone = it) } ?: splitRateOrNull()

/** The rate of the signed out and the signed in that these two limits spell, or null when they are not two. */
private fun ConfigValue.Items.splitRateOrNull(): ConfigRate? {
    if (items.size != 2) return null
    val signedOut = items.first().limitOrNull() ?: return null
    val signedIn = items.last().limitOrNull() ?: return null
    return ConfigRate(everyone = signedOut, signedIn = signedIn)
}
