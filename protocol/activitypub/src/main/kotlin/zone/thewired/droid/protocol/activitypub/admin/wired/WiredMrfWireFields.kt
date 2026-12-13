package zone.thewired.droid.protocol.activitypub.admin.wired

import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.protocol.admin.MrfConfigField
import zone.thewired.droid.protocol.activitypub.admin.pleroma.WireField
import zone.thewired.droid.protocol.activitypub.admin.pleroma.atom
import zone.thewired.droid.protocol.activitypub.admin.pleroma.dialect

/** The policies WiredBE lets an admin choose, by option name; its hashtag policy always runs, so it is not one. */
private val WIRED_POLICY_OPTIONS: Map<String, ConfigValue> =
    bareOptions(
        listOf(
            "simple",
            "keyword",
            "hellthread",
            "object_age",
            "tag",
            "anti_link_spam",
            "normalize_markup",
            "noop",
        ),
    )

/** What WiredBE can do to an old post, by option name. */
private val WIRED_AGE_ACTION_OPTIONS: Map<String, ConfigValue> =
    bareOptions(listOf("delist", "strip_followers", "reject"))

/** The MRF settings whose values WiredBE spells without module prefixes or colons. */
internal val WIRED_MRF_WIRE_FIELDS: Map<ConfigField, WireField> =
    mapOf(
        MrfConfigField.Policies to
            dialect(key = ":mrf", path = listOf("policies"), options = WIRED_POLICY_OPTIONS),
        MrfConfigField.AgeActions to
            dialect(key = ":mrf_object_age", path = listOf("actions"), options = WIRED_AGE_ACTION_OPTIONS),
    )

/** Options that are sent as their own [names]. */
private fun bareOptions(names: List<String>): Map<String, ConfigValue> = names.associateWith { atom(name = it) }
