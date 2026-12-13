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
}
