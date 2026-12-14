package zone.thewired.droid.protocol.activitypub.admin.pleroma

import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigKind
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.protocol.activitypub.admin.pleroma.ConfigTestFields.TestField

/** Where each test field lives on the wire; [TestField.Missing] and [TestField.Absent] are never answered. */
internal val TEST_FIELDS: Map<ConfigField, WireField> =
    mapOf(
        TestField.Name to instance("name"),
        TestField.Limit to instance("limit"),
        TestField.Open to instance("registrations_open"),
        TestField.Languages to instance("languages"),
        TestField.Ratio to WireField(":wired", ":peer_crawl", listOf("refresh_sample_ratio")),
        TestField.Uploader to
            WireField(
                group = ":pleroma",
                key = "Pleroma.Upload",
                path = listOf("uploader"),
                options =
                    mapOf(
                        "local" to ConfigValue.Text("Pleroma.Uploaders.Local"),
                        "s3" to ConfigValue.Text("Pleroma.Uploaders.S3"),
                    ),
            ),
        TestField.Actions to
            WireField(
                group = ":pleroma",
                key = ":mrf_object_age",
                path = listOf("actions"),
                options = mapOf("delist" to ConfigValue.Text(":delist"), "reject" to ConfigValue.Text(":reject")),
            ),
        TestField.Redirect to WireField(":pleroma", ":media_proxy", listOf("proxy_opts", "redirect_on_failure")),
        TestField.Reject to WireField(":pleroma", ":mrf_simple", listOf("reject")),
        TestField.Search to WireField(":pleroma", ":rate_limit", listOf("search")),
        TestField.Policies to WireField(":pleroma", ":ecto_repos"),
        TestField.Missing to instance("nope"),
        TestField.Absent to WireField(":pleroma", ":nowhere", listOf("x")),
    )

/** What the codec tests share beside [TEST_FIELDS]; nested here, as no test class of its own. */
internal object ConfigTestFields {
    /** The config fields the codec tests speak of. */
    enum class TestField(
        override val kind: ConfigKind,
    ) : ConfigField {
        Name(ConfigKind.Text),
        Limit(ConfigKind.Whole),
        Ratio(ConfigKind.Decimal),
        Open(ConfigKind.Flag),
        Languages(ConfigKind.TextList),
        Uploader(ConfigKind.Choice),
        Actions(ConfigKind.Choices),
        Redirect(ConfigKind.Flag),
        Reject(ConfigKind.PairList),
        Search(ConfigKind.Rate),
        Policies(ConfigKind.TextList),
        Missing(ConfigKind.Text),
        Absent(ConfigKind.Text),
    }
}

/** The wire place of a subkey of the instance settings. */
private fun instance(name: String): WireField = WireField(":pleroma", ":instance", listOf(name))
