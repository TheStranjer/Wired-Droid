package zone.thewired.droid.protocol.activitypub.admin.pleroma

import kotlinx.serialization.json.JsonElement
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigKind
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.protocol.activitypub.admin.pleroma.ConfigTestFields.TestField
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import kotlin.test.Test
import kotlin.test.assertEquals

class ConfigRequestsTest {
    /** A field that has no place on the wire. */
    private object Unplaced : ConfigField {
        /** A switch, though nothing reads it. */
        override val kind: ConfigKind = ConfigKind.Flag
    }

    /** The body saving [values] of the test fields. */
    private fun saved(vararg values: Pair<ConfigField, ConfigValue>): JsonElement =
        saveRequest(values.toMap(), TEST_FIELDS, DialectConfigCodec.PLEROMA)

    /** The body resetting [fields] of the test fields. */
    private fun reset(vararg fields: ConfigField): JsonElement = resetRequest(fields.toSet(), TEST_FIELDS)

    /** The body holding the JSON [entries]. */
    private fun body(entries: String): JsonElement = ApiJson.parseToJsonElement("""{"configs":[$entries]}""")

    /** The entry of the `:pleroma` group storing the JSON [value] under [key]. */
    private fun entry(
        key: String,
        value: String,
    ): String = """{"group":":pleroma","key":"$key","value":$value}"""

    /** The text value [text]. */
    private fun text(text: String): ConfigValue = ConfigValue.Text(text)

    @Test
    fun `fields of one key are saved in one entry`() {
        val value = """[{"tuple":[":name","New"]},{"tuple":[":limit",500]}]"""

        assertEquals(
            body(entry(":instance", value)),
            saved(TestField.Name to text("New"), TestField.Limit to ConfigValue.Whole(500)),
        )
    }

    @Test
    fun `a nested field is saved under its parent subkey`() {
        val value = """[{"tuple":[":proxy_opts",[{"tuple":[":redirect_on_failure",true]}]]}]"""

        assertEquals(body(entry(":media_proxy", value)), saved(TestField.Redirect to ConfigValue.Flag(true)))
    }

    @Test
    fun `a choice is saved as its wire value`() {
        val uploader = entry("Pleroma.Upload", """[{"tuple":[":uploader","Pleroma.Uploaders.S3"]}]""")
        val actions = entry(":mrf_object_age", """[{"tuple":[":actions",[":delist",":reject"]]}]""")

        assertEquals(
            body("$uploader,$actions"),
            saved(
                TestField.Uploader to text("s3"),
                TestField.Actions to ConfigValue.Items(listOf(text("delist"), text("reject"))),
            ),
        )
    }

    @Test
    fun `an unknown option name is saved as text`() {
        val value = """[{"tuple":[":uploader","Pleroma.Uploaders.IPFS"]}]"""

        assertEquals(
            body(entry("Pleroma.Upload", value)),
            saved(TestField.Uploader to text("Pleroma.Uploaders.IPFS")),
        )
    }

    @Test
    fun `a whole-key field replaces the key's value`() {
        val policies = ConfigValue.Items(listOf(text("Pleroma.Repo")))

        assertEquals(body(entry(":ecto_repos", """["Pleroma.Repo"]""")), saved(TestField.Policies to policies))
    }

    @Test
    fun `a field without a wire place is skipped`() {
        assertEquals(body(""), saved(Unplaced to ConfigValue.Flag(true)))
        assertEquals(body(""), reset(Unplaced))
    }

    @Test
    fun `a reset names the first subkey of each field`() {
        val instance = """{"group":":pleroma","key":":instance","delete":true,"subkeys":[":name",":limit"]}"""
        val proxy = """{"group":":pleroma","key":":media_proxy","delete":true,"subkeys":[":proxy_opts"]}"""

        assertEquals(body("$instance,$proxy"), reset(TestField.Name, TestField.Redirect, TestField.Limit))
    }

    @Test
    fun `resetting a whole-key field drops the key`() {
        val policies = """{"group":":pleroma","key":":ecto_repos","delete":true}"""

        assertEquals(body(policies), reset(TestField.Policies))
    }

    @Test
    fun `merging keeps both sides and the newer value wins`() {
        val older =
            ConfigValue.Keyword(
                mapOf("a" to ConfigValue.Keyword(mapOf("x" to text("1"), "y" to text("2"))), "b" to text("3")),
            )
        val newer =
            ConfigValue.Keyword(
                mapOf("a" to ConfigValue.Keyword(mapOf("y" to text("4"))), "c" to text("5")),
            )

        assertEquals(
            ConfigValue.Keyword(
                mapOf(
                    "a" to ConfigValue.Keyword(mapOf("x" to text("1"), "y" to text("4"))),
                    "b" to text("3"),
                    "c" to text("5"),
                ),
            ),
            older.mergedWith(newer),
        )
        assertEquals(text("6"), older.mergedWith(text("6")))
        assertEquals(newer, text("6").mergedWith(newer))
    }
}
