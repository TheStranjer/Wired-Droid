package zone.thewired.droid.protocol.activitypub.admin.pleroma

import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.protocol.activitypub.admin.pleroma.ConfigTestFields.TestField
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import kotlin.test.Test
import kotlin.test.assertEquals

/** The instance settings, with the name described. */
private const val NAMED =
    """{"group":":pleroma","key":":instance","children":[{"key":":name","description":"Its name"}]}"""

/** The subkey of a subkey, described. */
private const val REDIRECT = """{"key":":redirect_on_failure","description":"Redirects"}"""

/** The media proxy, spelled without colons, with a nested subkey. */
private const val REDIRECTING =
    """{"group":"pleroma","key":"media_proxy","children":[{"key":":proxy_opts","children":[$REDIRECT]}]}"""

/** A key described as a whole. */
private const val REPOS = """{"group":":pleroma","key":":ecto_repos","description":"The repos"}"""

/** The instance settings, with a blank description and a missing one. */
private const val UNDESCRIBED =
    """{"group":":pleroma","key":":instance","children":[{"key":":name","description":" "},{"key":":limit"}]}"""

/** A top-level entry that names no group. */
private const val GROUPLESS = """{"key":":media_proxy"}"""

class ConfigDescriptionsTest {
    /** The descriptions of the test fields in the answer [json]. */
    private fun described(json: String): Map<ConfigField, String> =
        ApiJson.decodeFromString<List<DescriptionEntity>>(json).describe(TEST_FIELDS)

    @Test
    fun `descriptions follow the path through children`() {
        val json = "[$NAMED,$REDIRECTING,$REPOS]"

        assertEquals(
            mapOf<ConfigField, String>(
                TestField.Name to "Its name",
                TestField.Redirect to "Redirects",
                TestField.Policies to "The repos",
            ),
            described(json),
        )
    }

    @Test
    fun `a blank or missing description is left out`() {
        val json = "[$UNDESCRIBED,$GROUPLESS]"

        assertEquals(emptyMap(), described(json))
    }
}
