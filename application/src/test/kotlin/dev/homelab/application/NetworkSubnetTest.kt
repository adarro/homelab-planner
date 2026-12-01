package dev.homelab.application

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.assertFailsWith

class NetworkSubnetTest {
    @Test
    fun `matches an IPv4 CIDR range`() {
        val subnet = NetworkSubnet.parse("192.168.20.0/24")

        assertTrue(subnet.contains("192.168.20.55"))
        assertFalse(subnet.contains("192.168.21.1"))
    }

    @Test
    fun `matches an IPv4 address and netmask`() {
        val subnet = NetworkSubnet.parse("192.168.30.0/255.255.255.0")

        assertTrue(subnet.contains("192.168.30.254"))
        assertFalse(subnet.contains("192.168.31.1"))
    }

    @Test
    fun `matches IPv6 CIDR ranges`() {
        val subnet = NetworkSubnet.parse("fd00:1234::/64")

        assertTrue(subnet.contains("fd00:1234::abcd"))
        assertFalse(subnet.contains("fd00:1235::1"))
    }

    @Test
    fun `rejects invalid addresses and non-contiguous masks`() {
        assertFailsWith<IllegalArgumentException> { NetworkSubnet.parse("192.168.1.0/255.0.255.0") }
        assertFailsWith<IllegalArgumentException> { NetworkSubnet.parse("host.local/24") }
    }
}
