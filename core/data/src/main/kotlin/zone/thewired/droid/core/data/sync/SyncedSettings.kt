package zone.thewired.droid.core.data.sync

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import zone.thewired.droid.core.datastore.AppSettings

/** The version of the document this app writes. */
private const val CURRENT_VERSION = 1

/** Reads documents leniently, because another client may have written more fields; writes every field. */
private val syncJson: Json =
    Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

/** The settings that follow the account to every device, as the document kept on the server. */
@Serializable
internal data class SyncedSettings(
    /** The version of the document's layout. */
    val version: Int = CURRENT_VERSION,
    /** The lowercase name of the theme. */
    val themeId: String,
    /** Whether avatars are shown. */
    val areAvatarsShown: Boolean,
    /** Whether media previews are shown. */
    val isMediaShown: Boolean,
    /** When the settings last changed, in epoch milliseconds; the newer document wins. */
    val updatedAt: Long,
)

/** These settings as a document stamped [updatedAt]; the settings that stay on the device are left out. */
internal fun AppSettings.toSynced(updatedAt: Long): SyncedSettings =
    SyncedSettings(
        themeId = themeId,
        areAvatarsShown = areAvatarsShown,
        isMediaShown = isMediaShown,
        updatedAt = updatedAt,
    )

/** These settings with the synced fields taken from [synced]; the settings that stay on the device are kept. */
internal fun AppSettings.withSynced(synced: SyncedSettings): AppSettings =
    copy(
        themeId = synced.themeId,
        areAvatarsShown = synced.areAvatarsShown,
        isMediaShown = synced.isMediaShown,
    )

/**
 * These settings with only the synced fields kept and every device setting (the active account, the push
 * switch, the listen display) at its default, so two values are equal when their synced fields are.
 */
internal fun AppSettings.syncedFieldsOnly(): AppSettings =
    AppSettings(themeId = themeId, areAvatarsShown = areAvatarsShown, isMediaShown = isMediaShown)

/** This document as JSON text. */
internal fun SyncedSettings.toJson(): String = syncJson.encodeToString(SyncedSettings.serializer(), this)

/** The document in [text], or null when it is not one. */
internal fun parseSyncedSettings(text: String): SyncedSettings? =
    try {
        syncJson.decodeFromString(SyncedSettings.serializer(), text)
    } catch (ignored: SerializationException) {
        null
    }
