package zone.thewired.droid.feature.admin

import zone.thewired.droid.core.protocol.admin.isStaffOnly
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Checks what the admin sections say about themselves. */
class AdminSectionTest {
    /** A section for everyone would show the panel to ordinary accounts. */
    @Test
    fun `every section needs a staff-only capability`() {
        assertTrue(AdminSection.entries.all { it.capability.isStaffOnly })
    }

    /** Two buttons with one name could not be told apart. */
    @Test
    fun `no two sections share a label`() {
        assertEquals(
            AdminSection.entries.size,
            AdminSection.entries
                .map { it.label }
                .toSet()
                .size,
        )
    }
}
