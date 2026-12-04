package zone.thewired.droid.core.data.sync

import zone.thewired.droid.core.datastore.AppSettings
import zone.thewired.droid.core.datastore.ListenAgeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SyncedSettingsTest {
    @Test
    fun `the synced fields make a document and come back from it`() {
        val settings = AppSettings(themeId = "bnet", areAvatarsShown = false, isMediaShown = false, activeAccount = "a")
        val synced = settings.toSynced(updatedAt = 7)
        assertEquals(
            SyncedSettings(version = 1, themeId = "bnet", areAvatarsShown = false, isMediaShown = false, updatedAt = 7),
            synced,
        )
        assertEquals(settings.copy(activeAccount = null), AppSettings().withSynced(synced))
    }

    @Test
    fun `the fields that stay on the device are kept when a document is applied`() {
        val applied =
            AppSettings(
                activeAccount = "a",
            ).withSynced(
                SyncedSettings(
                    version = 1,
                    themeId = "lain",
                    areAvatarsShown = true,
                    isMediaShown = true,
                    updatedAt = 1,
                ),
            )
        assertEquals("a", applied.activeAccount)
        assertEquals(AppSettings(themeId = "lain"), applied.syncedFieldsOnly().copy(activeAccount = null))
        assertNull(applied.syncedFieldsOnly().activeAccount)
    }

    @Test
    fun `the push switch never syncs`() {
        val settings = AppSettings(isPushEnabled = true)
        assertEquals(false, settings.syncedFieldsOnly().isPushEnabled)
        val document =
            SyncedSettings(version = 1, themeId = "lain", areAvatarsShown = true, isMediaShown = true, updatedAt = 1)
        assertEquals(true, settings.withSynced(document).isPushEnabled)
    }

    @Test
    fun `the listen display never syncs`() {
        val settings =
            AppSettings(
                areListensShown = false,
                listenMaxAgeAmount = 5,
                listenMaxAgeUnit = ListenAgeUnit.Hours,
                themeId = "lain",
            )
        assertEquals(AppSettings(themeId = "lain"), settings.syncedFieldsOnly())
        val document =
            SyncedSettings(version = 1, themeId = "bnet", areAvatarsShown = true, isMediaShown = true, updatedAt = 1)
        assertEquals(settings.copy(themeId = "bnet"), settings.withSynced(document))
    }

    @Test
    fun `a document is written with every field`() {
        assertEquals(
            """{"version":1,"themeId":"wired","areAvatarsShown":true,"isMediaShown":true,"updatedAt":3}""",
            AppSettings().toSynced(updatedAt = 3).toJson(),
        )
    }

    @Test
    fun `a document is read back and garbage is not`() {
        val synced =
            SyncedSettings(version = 1, themeId = "lain", areAvatarsShown = false, isMediaShown = true, updatedAt = 42)
        assertEquals(synced, parseSyncedSettings(synced.toJson()))
        assertNull(parseSyncedSettings("""{"themeId":"lain"}"""))
        assertNull(parseSyncedSettings("nope"))
    }
}
