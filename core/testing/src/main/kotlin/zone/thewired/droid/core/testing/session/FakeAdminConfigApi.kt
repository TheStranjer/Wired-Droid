package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.protocol.admin.AdminConfigApi
import zone.thewired.droid.core.protocol.admin.AdminConfigSnapshot
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.session.FakeDefaults.UNSUPPORTED

/** An [AdminConfigApi] whose answers tests set; records every call in [calls]. */
public class FakeAdminConfigApi : AdminConfigApi {
    /**
     * Every call, oldest first: "config", "descriptions", "save <field names, sorted, comma-separated>",
     * "reset <field names, sorted, comma-separated>", "needsReboot", "restart".
     */
    public val calls: MutableList<String> = mutableListOf()

    /** What config() answers. */
    public var config: suspend () -> Outcome<AdminConfigSnapshot> = { UNSUPPORTED }

    /** What descriptions() answers. */
    public var descriptions: suspend () -> Outcome<Map<ConfigField, String>> = { UNSUPPORTED }

    /** What save() answers. */
    public var save: suspend (Map<ConfigField, ConfigValue>) -> Outcome<AdminConfigSnapshot> = { UNSUPPORTED }

    /** What reset() answers. */
    public var reset: suspend (Set<ConfigField>) -> Outcome<AdminConfigSnapshot> = { UNSUPPORTED }

    /** What needsReboot() answers. */
    public var needsReboot: suspend () -> Outcome<Boolean> = { UNSUPPORTED }

    /** What restart() answers. */
    public var restart: suspend () -> Outcome<Unit> = { UNSUPPORTED }

    override suspend fun config(): Outcome<AdminConfigSnapshot> {
        calls += "config"
        return config.invoke()
    }

    override suspend fun descriptions(): Outcome<Map<ConfigField, String>> {
        calls += "descriptions"
        return descriptions.invoke()
    }

    override suspend fun save(values: Map<ConfigField, ConfigValue>): Outcome<AdminConfigSnapshot> {
        calls += "save ${names(values.keys)}"
        return save.invoke(values)
    }

    override suspend fun reset(fields: Set<ConfigField>): Outcome<AdminConfigSnapshot> {
        calls += "reset ${names(fields)}"
        return reset.invoke(fields)
    }

    override suspend fun needsReboot(): Outcome<Boolean> {
        calls += "needsReboot"
        return needsReboot.invoke()
    }

    override suspend fun restart(): Outcome<Unit> {
        calls += "restart"
        return restart.invoke()
    }

    /** The text recorded for [fields]: their names, sorted. */
    private fun names(fields: Set<ConfigField>): String =
        fields
            .asSequence()
            .map { it.toString() }
            .sorted()
            .joinToString(separator = ",")
}
