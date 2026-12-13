package zone.thewired.droid.core.testing

import zone.thewired.droid.core.protocol.admin.AdminConfigSnapshot
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigKind
import zone.thewired.droid.core.protocol.admin.ConfigSetting
import zone.thewired.droid.core.protocol.admin.ConfigValue

/** Config values and snapshots for tests and screenshots. */
public object ConfigSamples {
    /** The first option a sample choice offers, and the one it has picked. */
    private const val FIRST_OPTION = "first"

    /** The sample whole number. */
    private const val WHOLE_NUMBER = 5_000L

    /** The sample number with a fraction. */
    private const val FRACTION = 0.1

    /** The window of a sample rate limit, in milliseconds. */
    private const val RATE_WINDOW_MILLIS = 1_000L

    /** The requests a sample rate limit allows someone signed out. */
    private const val SIGNED_OUT_REQUESTS = 10L

    /** The requests a sample rate limit allows someone signed in. */
    private const val SIGNED_IN_REQUESTS = 30L

    /** The sample long text. */
    private const val LONG_TEXT = "a place for friends\nand their friends"

    /** The options a sample Choice or Choices field offers. */
    public val OPTIONS: List<String> = listOf(FIRST_OPTION, "second")

    /** The sample value of every kind. */
    private val VALUES: Map<ConfigKind, ConfigValue> =
        mapOf(
            ConfigKind.Flag to ConfigValue.Flag(isOn = true),
            ConfigKind.Whole to ConfigValue.Whole(number = WHOLE_NUMBER),
            ConfigKind.Decimal to ConfigValue.Decimal(number = FRACTION),
            ConfigKind.Text to text(value = "example"),
            ConfigKind.LongText to text(value = LONG_TEXT),
            ConfigKind.Secret to text(value = "hunter2"),
            ConfigKind.Choice to text(value = FIRST_OPTION),
            ConfigKind.Choices to ConfigValue.Items(items = listOf(text(value = FIRST_OPTION))),
            ConfigKind.TextList to ConfigValue.Items(items = listOf(text(value = "one"), text(value = "two"))),
            ConfigKind.TextPair to pair(first = "Wired", second = "admin@example.social"),
            ConfigKind.PairList to
                ConfigValue.Items(
                    items = listOf(text(value = "spam.example"), pair(first = "bad.example", second = "abuse")),
                ),
            ConfigKind.Rate to
                ConfigValue.Items(
                    items = listOf(rate(requests = SIGNED_OUT_REQUESTS), rate(requests = SIGNED_IN_REQUESTS)),
                ),
            ConfigKind.TextMap to ConfigValue.Keyword(entries = mapOf("verify" to text(value = "verify_peer"))),
        )

    /** A plausible value of [kind]. */
    public fun value(kind: ConfigKind): ConfigValue = VALUES.getValue(kind)

    /** A snapshot holding [fields], each with [value] of its kind, [OPTIONS] for choices, and none stored. */
    public fun snapshot(
        fields: Collection<ConfigField>,
        needsReboot: Boolean = false,
    ): AdminConfigSnapshot =
        AdminConfigSnapshot(
            settings = fields.associateWith { setting(field = it) },
            isRebootNeeded = needsReboot,
        )

    /** The sample setting of [field]. */
    private fun setting(field: ConfigField): ConfigSetting {
        val isChoice = field.kind == ConfigKind.Choice || field.kind == ConfigKind.Choices
        return ConfigSetting(
            field = field,
            value = value(field.kind),
            options = if (isChoice) OPTIONS else emptyList(),
        )
    }

    /** A text value holding [value]. */
    private fun text(value: String): ConfigValue = ConfigValue.Text(text = value)

    /** A tuple of the texts [first] and [second]. */
    private fun pair(
        first: String,
        second: String,
    ): ConfigValue = ConfigValue.Tuple(items = listOf(text(value = first), text(value = second)))

    /** A rate limit of [requests] per window. */
    private fun rate(requests: Long): ConfigValue =
        ConfigValue.Tuple(
            items = listOf(ConfigValue.Whole(number = RATE_WINDOW_MILLIS), ConfigValue.Whole(number = requests)),
        )
}
