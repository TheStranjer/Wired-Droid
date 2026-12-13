package zone.thewired.droid.protocol.activitypub.admin.pleroma

import io.ktor.http.HttpStatusCode
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.admin.AdminConfigApi
import zone.thewired.droid.core.protocol.admin.AdminConfigSnapshot
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.admin.PLEROMA_ADMIN_ROOT
import zone.thewired.droid.protocol.activitypub.admin.andThen
import zone.thewired.droid.protocol.activitypub.api.ApiClient

/** Where the config is read and written. */
private const val CONFIG_PATH = "$PLEROMA_ADMIN_ROOT/config"

/** Where the server describes its config keys. */
private const val DESCRIPTIONS_PATH = "$PLEROMA_ADMIN_ROOT/config/descriptions"

/** Where the server says whether a change waits for a restart. */
private const val NEED_REBOOT_PATH = "$PLEROMA_ADMIN_ROOT/need_reboot"

/** Where the server is told to restart. */
private const val RESTART_PATH = "$PLEROMA_ADMIN_ROOT/restart"

/** What the error of a server that keeps its config in a file names: the setting that would change that. */
private const val FILE_ONLY_MARK = "configurable_from_database"

/**
 * The dialect's config API: [fields] say where each field lives, [codec] how values are spelled, and
 * [isPathRequired] whether a subkey the server leaves out of an answered key is one it cannot take.
 */
internal class PleromaAdminConfig(
    /** Calls the server. */
    private val api: ApiClient,
    /** How the server spells values. */
    private val codec: ConfigCodec,
    /** Where each field lives on the wire. */
    private val fields: Map<ConfigField, WireField>,
    /** Whether a missing subkey is one the server cannot take. */
    private val isPathRequired: Boolean,
) : AdminConfigApi {
    /** Reads the server's config. */
    override suspend fun config(): Outcome<AdminConfigSnapshot> =
        api
            .get<ConfigBody>(CONFIG_PATH)
            .map { it.body.toSnapshot(fields = fields, codec = codec, isPathRequired = isPathRequired) }
            .fileOnly()

    /** Reads the server's help text. */
    override suspend fun descriptions(): Outcome<Map<ConfigField, String>> =
        api
            .get<List<DescriptionEntity>>(DESCRIPTIONS_PATH)
            .map { it.body.describe(fields) }
            .fileOnly()

    /** Stores [values], then reads the config again. */
    override suspend fun save(values: Map<ConfigField, ConfigValue>): Outcome<AdminConfigSnapshot> =
        api
            .postJson<Unit>(CONFIG_PATH, body = saveRequest(values = values, fields = fields, codec = codec))
            .fileOnly()
            .andThen { config() }

    /** Drops the stored values of [fields], then reads the config again. */
    override suspend fun reset(fields: Set<ConfigField>): Outcome<AdminConfigSnapshot> =
        api
            .postJson<Unit>(CONFIG_PATH, body = resetRequest(reset = fields, fields = this.fields))
            .fileOnly()
            .andThen { config() }

    /** Asks whether a change waits for a restart. */
    override suspend fun needsReboot(): Outcome<Boolean> =
        api.get<RebootEntity>(NEED_REBOOT_PATH).map { it.body.isRebootNeeded }

    /** Restarts the server. */
    override suspend fun restart(): Outcome<Unit> = api.get<Unit>(RESTART_PATH).map { }
}

/** This outcome, with the refusal of a server that keeps its config in a file read as unsupported. */
private fun <T> Outcome<T>.fileOnly(): Outcome<T> {
    val error = (this as? Outcome.Failure)?.error
    val isFileOnly =
        error is SessionError.Server &&
            error.status == HttpStatusCode.BadRequest.value &&
            FILE_ONLY_MARK in error.message
    return if (isFileOnly) Outcome.Failure(SessionError.Unsupported(Capability.AdminConfig)) else this
}
