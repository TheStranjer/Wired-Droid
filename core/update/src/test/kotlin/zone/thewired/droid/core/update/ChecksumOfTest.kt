package zone.thewired.droid.core.update

import zone.thewired.droid.core.testing.Fixtures
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ChecksumOfTest {
    private val hash = "80622c85a663992cb36ce91ae625e768eb63a740aed7470e02f9383ad7e5fe75"

    @Test
    fun `reads the two space form`() {
        val sums = Fixtures.read("github/SHA256SUMS")
        assertEquals(hash, checksumOf(sums = sums, fileName = "wired-droid-1.0.0.apk"))
        assertEquals(
            "adc0e8ddb5adffbc233beb92e1b39f89e28e769ac5c91d47931bf0e6c17c8667",
            checksumOf(sums = sums, fileName = "wired-droid-1.0.0-mapping.txt"),
        )
    }

    @Test
    fun `reads the binary mode form`() {
        assertEquals(hash, checksumOf(sums = "$hash *a.apk\n", fileName = "a.apk"))
    }

    @Test
    fun `skips blank and unmatched lines`() {
        val sums = listOf("", "nonsense", "$hash  a.apk").joinToString(separator = System.lineSeparator())
        assertEquals(hash, checksumOf(sums = sums, fileName = "a.apk"))
    }

    @Test
    fun `has nothing for a missing name`() {
        assertNull(checksumOf(sums = "$hash  a.apk", fileName = "b.apk"))
    }

    @Test
    fun `rejects a short hash`() {
        assertNull(checksumOf(sums = "abc123  a.apk", fileName = "a.apk"))
    }

    @Test
    fun `lowercases the hash`() {
        assertEquals(hash, checksumOf(sums = "${hash.uppercase()}  a.apk", fileName = "a.apk"))
    }
}
