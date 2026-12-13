package zone.thewired.droid.feature.admin.config

import androidx.annotation.StringRes
import zone.thewired.droid.feature.admin.R

/** What the two halves of a pair are called in a row. */
internal enum class PairLabels(
    /** The name of the first half. */
    @param:StringRes val first: Int,
    /** The name of the second half. */
    @param:StringRes val second: Int,
) {
    /** A name and its value: headers, map entries. */
    NameValue(R.string.admin_config_pair_name, R.string.admin_config_pair_value),

    /** A domain and why: MRF lists, quarantined instances. */
    DomainReason(R.string.admin_config_pair_domain, R.string.admin_config_pair_reason),

    /** A pattern and its replacement. */
    PatternReplacement(R.string.admin_config_pair_pattern, R.string.admin_config_pair_replacement),

    /** A sender's name and address. */
    NameAddress(R.string.admin_config_pair_name, R.string.admin_config_pair_address),
}
