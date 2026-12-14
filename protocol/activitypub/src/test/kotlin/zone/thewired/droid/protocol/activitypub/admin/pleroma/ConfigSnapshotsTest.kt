package zone.thewired.droid.protocol.activitypub.admin.pleroma

import zone.thewired.droid.core.protocol.admin.AdminConfigSnapshot
import zone.thewired.droid.core.protocol.admin.ConfigSetting
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.protocol.activitypub.admin.pleroma.ConfigTestFields.TestField
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The instance settings' value: a name and a limit. */
private const val INSTANCE_VALUE = """[{"tuple":[":name","Hyperborea"]},{"tuple":[":limit",5000]}]"""

/** The instance entry, with the name stored. */
private const val INSTANCE = """{"group":":pleroma","key":":instance","value":$INSTANCE_VALUE,"db":[":name"]}"""

/** The media proxy's value, a keyword list inside another. */
private const val PROXY_VALUE = """[{"tuple":[":proxy_opts",[{"tuple":[":redirect_on_failure",true]}]]}]"""

/** The media proxy entry, stored. */
private const val PROXY = """{"group":":pleroma","key":":media_proxy","value":$PROXY_VALUE,"db":[":proxy_opts"]}"""

/** An entry whose whole value is a plain list, stored. */
private const val REPOS = """{"group":":pleroma","key":":ecto_repos","value":["Pleroma.Repo"],"db":[":ecto_repos"]}"""

/** The peer crawl's value, a fraction. */
private const val CRAWL_VALUE = """[{"tuple":[":refresh_sample_ratio",0.1]}]"""

/** An entry of another group, with nothing stored. */
private const val CRAWL = """{"group":":wired","key":":peer_crawl","value":$CRAWL_VALUE}"""

/** An answer holding most of the test fields. */
private const val ANSWER = """{"configs":[$INSTANCE,$PROXY,$REPOS,$CRAWL],"need_reboot":false}"""

class ConfigSnapshotsTest {
    /** The snapshot of the test fields in the answer [body]. */
    private fun snapshot(
        body: String,
        isPathRequired: Boolean = false,
    ): AdminConfigSnapshot =
        ApiJson
            .decodeFromString<ConfigBody>(body)
            .toSnapshot(TEST_FIELDS, DialectConfigCodec.PLEROMA, isPathRequired)

    /** A body holding one entry of the `:pleroma` group: [key] with the JSON [value]. */
    private fun entry(
        key: String,
        value: String,
    ): String = """{"configs":[{"group":":pleroma","key":"$key","value":$value}]}"""

    /** The setting of [field] in this snapshot. */
    private fun AdminConfigSnapshot.of(field: TestField): ConfigSetting = settings[field] ?: error("no $field")

    /** The text values [texts] as items. */
    private fun items(vararg texts: String): ConfigValue = ConfigValue.Items(texts.map { ConfigValue.Text(it) })

    @Test
    fun `fields read from their group key and path`() {
        val snapshot = snapshot(ANSWER)

        assertEquals(ConfigValue.Text("Hyperborea"), snapshot.of(TestField.Name).value)
        assertEquals(ConfigValue.Whole(5000), snapshot.of(TestField.Limit).value)
        assertEquals(ConfigValue.Flag(true), snapshot.of(TestField.Redirect).value)
        assertEquals(ConfigValue.Decimal(0.1), snapshot.of(TestField.Ratio).value)
        assertEquals(items("Pleroma.Repo"), snapshot.of(TestField.Policies).value)
        assertEquals(emptyList(), snapshot.of(TestField.Name).options)
    }

    @Test
    fun `a path walks through a map as well`() {
        val body = entry(":media_proxy", """[{"tuple":[":proxy_opts",{"redirect_on_failure":false}]}]""")

        assertEquals(ConfigValue.Flag(false), snapshot(body).of(TestField.Redirect).value)
    }

    @Test
    fun `names match with or without a colon`() {
        val body = """{"configs":[{"group":"pleroma","key":"instance","value":[{"tuple":[":name","Bare"]}]}]}"""

        assertEquals(ConfigValue.Text("Bare"), snapshot(body).of(TestField.Name).value)
    }

    @Test
    fun `a field whose key the server lacks is left out`() {
        assertNull(snapshot(ANSWER, isPathRequired = false).settings[TestField.Absent])
        assertNull(snapshot(ANSWER, isPathRequired = true).settings[TestField.Absent])
    }

    @Test
    fun `a missing subkey of an answered key is empty unless paths are required`() {
        val body = entry(":media_proxy", "[]")

        assertEquals(ConfigValue.Empty, snapshot(ANSWER).of(TestField.Missing).value)
        assertNull(snapshot(ANSWER, isPathRequired = true).settings[TestField.Missing])
        assertEquals(ConfigValue.Empty, snapshot(body).of(TestField.Redirect).value)
        assertNull(snapshot(body, isPathRequired = true).settings[TestField.Redirect])
    }

    @Test
    fun `a choice reads as its option name`() {
        val body = entry("Pleroma.Upload", """[{"tuple":[":uploader","Pleroma.Uploaders.S3"]}]""")

        val setting = snapshot(body).of(TestField.Uploader)

        assertEquals(ConfigValue.Text("s3"), setting.value)
        assertEquals(listOf("local", "s3"), setting.options)
    }

    @Test
    fun `an unknown choice value is kept and offered`() {
        val body = entry("Pleroma.Upload", """[{"tuple":[":uploader","Pleroma.Uploaders.IPFS"]}]""")

        val setting = snapshot(body).of(TestField.Uploader)

        assertEquals(ConfigValue.Text("Pleroma.Uploaders.IPFS"), setting.value)
        assertEquals(listOf("local", "s3", "Pleroma.Uploaders.IPFS"), setting.options)
    }

    @Test
    fun `an unknown choice that is not text is kept as its JSON`() {
        val body = entry("Pleroma.Upload", """[{"tuple":[":uploader",7]}]""")

        assertEquals(ConfigValue.Text("7"), snapshot(body).of(TestField.Uploader).value)
    }

    @Test
    fun `choices map each item`() {
        val body = entry(":mrf_object_age", """[{"tuple":[":actions",[":delist",":reject",":strip"]]}]""")

        val setting = snapshot(body).of(TestField.Actions)

        assertEquals(items("delist", "reject", ":strip"), setting.value)
        assertEquals(listOf("delist", "reject", ":strip"), setting.options)
    }

    @Test
    fun `a missing choice stays empty and offers the known options`() {
        val body = entry(":mrf_object_age", "[]")

        val setting = snapshot(body).of(TestField.Actions)

        assertEquals(ConfigValue.Empty, setting.value)
        assertEquals(listOf("delist", "reject"), setting.options)
        assertEquals(ConfigValue.Empty, snapshot(entry("Pleroma.Upload", "[]")).of(TestField.Uploader).value)
    }

    @Test
    fun `stored subkeys mark their fields stored`() {
        val snapshot = snapshot(ANSWER)

        assertTrue(snapshot.of(TestField.Name).isStored)
        assertFalse(snapshot.of(TestField.Limit).isStored)
        assertTrue(snapshot.of(TestField.Redirect).isStored)
        assertTrue(snapshot.of(TestField.Policies).isStored)
        assertFalse(snapshot(entry(":ecto_repos", "[]")).of(TestField.Policies).isStored)
    }

    @Test
    fun `need_reboot carries over`() {
        assertTrue(snapshot("""{"configs":[],"need_reboot":true}""").isRebootNeeded)
        assertFalse(snapshot(ANSWER).isRebootNeeded)
    }

    @Test
    fun `the restart answer reads need_reboot`() {
        val waiting = ApiJson.decodeFromString<RebootEntity>("""{"need_reboot":true}""")

        assertEquals(RebootEntity(isRebootNeeded = true), waiting)
        assertTrue(waiting.isRebootNeeded)
        assertFalse(ApiJson.decodeFromString<RebootEntity>("{}").isRebootNeeded)
    }
}
