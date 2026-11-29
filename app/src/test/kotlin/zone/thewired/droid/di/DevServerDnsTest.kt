package zone.thewired.droid.di

import okhttp3.Dns
import java.net.InetAddress
import kotlin.test.Test
import kotlin.test.assertEquals

class DevServerDnsTest {
    private val fallbackAddress = InetAddress.getByAddress(byteArrayOf(192.toByte(), 0, 2, 7))
    private val devAddress = InetAddress.getByAddress(byteArrayOf(10, 0, 2, 2))
    private val asked = mutableListOf<String>()
    private val fallback =
        Dns { hostname ->
            asked += hostname
            listOf(fallbackAddress)
        }

    @Test
    fun `resolves test hosts to the configured address`() {
        val dns = DevServerDns("10.0.2.2", fallback)
        assertEquals(listOf(devAddress), dns.lookup("wired1.test"))
        assertEquals(listOf(devAddress), dns.lookup("MASTODON.TEST"))
        assertEquals(emptyList(), asked)
    }

    @Test
    fun `sends other hosts to the fallback`() {
        val dns = DevServerDns("10.0.2.2", fallback)
        assertEquals(listOf(fallbackAddress), dns.lookup("example.org"))
        assertEquals(listOf(fallbackAddress), dns.lookup("test.example.org"))
        assertEquals(listOf("example.org", "test.example.org"), asked)
    }

    @Test
    fun `sends everything to the fallback when the address is blank`() {
        val dns = DevServerDns("", fallback)
        assertEquals(listOf(fallbackAddress), dns.lookup("wired1.test"))
        assertEquals(listOf("wired1.test"), asked)
    }

    @Test
    fun `uses the system resolver by default`() {
        assertEquals(listOf(devAddress), DevServerDns("10.0.2.2").lookup("wired1.test"))
    }
}
