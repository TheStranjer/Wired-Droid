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
}
