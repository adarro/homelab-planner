/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2026
 *
 * Author: Andre White.
 * FILE: NetworkSubnet.kt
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

import java.net.InetAddress

class NetworkSubnet private constructor(
    private val networkAddress: ByteArray,
    private val prefixLength: Int,
) {
    fun contains(address: String): Boolean {
        val candidate = parseAddress(address) ?: return false
        if (candidate.size != networkAddress.size) return false
        for (bit in 0 until prefixLength) {
            val byteIndex = bit / 8
            val mask = 1 shl (7 - bit % 8)
            if ((networkAddress[byteIndex].toInt() and mask) != (candidate[byteIndex].toInt() and mask)) {
                return false
            }
        }
        return true
    }

    companion object {
        fun parse(value: String): NetworkSubnet {
            val parts = value.trim().split("/", limit = 2)
            require(parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                "Subnet must be an address/prefix or an address/netmask."
            }
            val address =
                parseAddress(parts[0])
                    ?: throw IllegalArgumentException("Subnet contains an invalid IP address.")
            val prefix =
                parts[1].toIntOrNull()?.also {
                    require(it in 0..address.size * 8) { "Subnet prefix is outside the address range." }
                } ?: parseNetmask(parts[1], address.size)
            return NetworkSubnet(address, prefix)
        }

        private fun parseNetmask(
            value: String,
            addressSize: Int,
        ): Int {
            require(addressSize == 4) { "IPv6 subnets must use a numeric prefix." }
            val mask =
                parseAddress(value)
                    ?: throw IllegalArgumentException("Subnet contains an invalid netmask.")
            require(mask.size == 4) { "IPv4 netmasks must contain four octets." }
            var prefix = 0
            var sawZero = false
            mask.forEach { byte ->
                for (bit in 7 downTo 0) {
                    if ((byte.toInt() and (1 shl bit)) != 0) {
                        require(!sawZero) { "IPv4 netmask must be contiguous." }
                        prefix++
                    } else {
                        sawZero = true
                    }
                }
            }
            return prefix
        }

        private fun parseAddress(value: String): ByteArray? {
            if (value.isBlank() || value != value.trim()) return null
            if (!value.contains(':')) {
                val octets = value.split('.')
                if (octets.size != 4) return null
                val values = octets.map { it.toIntOrNull()?.takeIf { octet -> octet in 0..255 } ?: return null }
                return values.map(Int::toByte).toByteArray()
            }
            if (!value.matches(Regex("[0-9a-fA-F:.]+"))) return null
            return runCatching { InetAddress.getByName(value).address.takeIf { it.size == 16 } }.getOrNull()
        }
    }
}
