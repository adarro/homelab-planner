/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2026
 *
 * Author: Andre White.
 * FILE: NetworkSubnetTest.kt
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.truthencode.homelab.application

import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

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
