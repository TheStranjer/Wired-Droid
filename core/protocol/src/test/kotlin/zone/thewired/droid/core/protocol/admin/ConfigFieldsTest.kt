package zone.thewired.droid.core.protocol.admin

import kotlin.test.Test
import kotlin.test.assertEquals

/** Tests the fields of each config tab. */
class ConfigFieldsTest {
    @Test
    fun `instance and registration fields keep their kinds`() {
        assertEquals(20, InstanceConfigField.entries.size)
        assertEquals(23, RegistrationConfigField.entries.size)
        assertEquals(ConfigKind.TextPair, RegistrationConfigField.WelcomeEmailSender.kind)
        val fields: List<ConfigField> = InstanceConfigField.entries + RegistrationConfigField.entries
        assertEquals(fields.size, fields.map { it.kind }.size)
    }

    @Test
    fun `sign-in limit and rate fields keep their kinds`() {
        assertEquals(25, AuthConfigField.entries.size)
        assertEquals(16, LimitConfigField.entries.size)
        assertEquals(10, RateConfigField.entries.size)
        assertEquals(ConfigKind.TextMap, AuthConfigField.LdapTlsOptions.kind)
        val fields: List<ConfigField> = AuthConfigField.entries + LimitConfigField.entries + RateConfigField.entries
        assertEquals(fields.size, fields.map { it.kind }.size)
    }

    @Test
    fun `post link upload and media proxy fields keep their kinds`() {
        assertEquals(4, PostConfigField.entries.size)
        assertEquals(6, LinkConfigField.entries.size)
        assertEquals(15, UploadConfigField.entries.size)
        assertEquals(17, MediaProxyConfigField.entries.size)
        assertEquals(ConfigKind.PairList, MediaProxyConfigField.HttpHeaders.kind)
        val fields: List<ConfigField> =
            PostConfigField.entries + LinkConfigField.entries + UploadConfigField.entries +
                MediaProxyConfigField.entries
        assertEquals(fields.size, fields.map { it.kind }.size)
    }

    @Test
    fun `federation mrf and http fields keep their kinds`() {
        assertEquals(15, FederationConfigField.entries.size)
        assertEquals(23, MrfConfigField.entries.size)
        assertEquals(14, HttpConfigField.entries.size)
        assertEquals(ConfigKind.PairList, MrfConfigField.KeywordReplace.kind)
        assertEquals(ConfigKind.Secret, HttpConfigField.VapidPrivateKey.kind)
        val fields: List<ConfigField> =
            FederationConfigField.entries + MrfConfigField.entries + HttpConfigField.entries
        assertEquals(fields.size, fields.map { it.kind }.size)
    }

    @Test
    fun `mailer monitoring and other fields keep their kinds`() {
        assertEquals(21, MailerConfigField.entries.size)
        assertEquals(7, MonitoringConfigField.entries.size)
        assertEquals(10, OtherConfigField.entries.size)
        assertEquals(ConfigKind.Secret, MailerConfigField.Password.kind)
        val fields: List<ConfigField> =
            MailerConfigField.entries + MonitoringConfigField.entries + OtherConfigField.entries
        assertEquals(fields.size, fields.map { it.kind }.size)
    }

    @Test
    fun `job queue fields keep their kinds`() {
        assertEquals(27, JobQueueConfigField.entries.size)
        assertEquals(
            listOf(JobQueueConfigField.ReclaimMultiplier),
            JobQueueConfigField.entries.filter { it.kind == ConfigKind.Decimal },
        )
        assertEquals(26, JobQueueConfigField.entries.count { it.kind == ConfigKind.Whole })
    }

    @Test
    fun `peer crawl fields keep their kinds`() {
        assertEquals(5, PeerCrawlConfigField.entries.size)
        assertEquals(ConfigKind.Decimal, PeerCrawlConfigField.RefreshSampleRatio.kind)
        assertEquals(4, PeerCrawlConfigField.entries.count { it.kind == ConfigKind.Whole })
    }

    @Test
    fun `connected fields keep their kinds`() {
        assertEquals(4, ConnectedConfigField.entries.size)
        assertEquals(ConfigKind.Choice, ConnectedConfigField.Mode.kind)
        assertEquals(3, ConnectedConfigField.entries.count { it.kind == ConfigKind.Flag })
    }
}
