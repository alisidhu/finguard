package com.finguard.sdk.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Behaviour and attack tests for [PinningPolicy] and its building blocks.
 *
 * SHA-256 pins below are Base64 of real 32 byte digests; the "wrong length" and
 * "not Base64" fixtures are deliberately malformed to exercise the validation path.
 */
class PinningPolicyTest {
    // Base64 of 32 byte SHA-256 digests (valid pins).
    private val primaryPin = "47DEQpj8HBSa+/TImW+5JCeuQeRkm5NMpJWZG3hSuFU="
    private val backupPin = "RJipDtKpvdbjun3xZl08F1QoAWr4ZTzjzjzjzjzjzjQ="
    private val thirdPin = "YWJjZGVmZ2hpamtsbW5vcHFyc3R1dnd4eXowMTIzNDU="

    private val oneDayMillis = 24L * 60 * 60 * 1000

    private fun validHost(): HostPins = HostPins.of("api.bank.example", listOf(primaryPin, backupPin))

    // --- CertificatePin ---

    @Test
    fun `valid base64 sha256 pin is accepted`() {
        assertEquals(primaryPin, CertificatePin.parse(primaryPin).base64)
    }

    @Test
    fun `pin that is not base64 is rejected`() {
        assertThrows(PinningConfigException::class.java) {
            CertificatePin.parse("this is not base64!!!")
        }
    }

    @Test
    fun `pin of the wrong length is rejected`() {
        // Base64 of only 4 bytes, not 32.
        assertThrows(PinningConfigException::class.java) {
            CertificatePin.parse("AAAAAA==")
        }
    }

    @Test
    fun `blank pin is rejected`() {
        assertThrows(PinningConfigException::class.java) {
            CertificatePin.parse("   ")
        }
    }

    @Test
    fun `pin renders in okhttp sha256 syntax`() {
        assertEquals("sha256/$primaryPin", CertificatePin.parse(primaryPin).okHttpPinSyntax)
    }

    // --- HostPins: mandatory backup pin ---

    @Test
    fun `host with a primary and a backup pin is accepted`() {
        val host = HostPins.of("api.bank.example", listOf(primaryPin, backupPin))

        assertEquals("api.bank.example", host.hostname)
        assertEquals(2, host.pins.size)
    }

    @Test
    fun `host with a single pin is rejected`() {
        assertThrows(PinningConfigException::class.java) {
            HostPins.of("api.bank.example", listOf(primaryPin))
        }
    }

    @Test
    fun `duplicate pins do not satisfy the backup requirement`() {
        assertThrows(PinningConfigException::class.java) {
            HostPins.of("api.bank.example", listOf(primaryPin, primaryPin))
        }
    }

    @Test
    fun `blank hostname is rejected`() {
        assertThrows(PinningConfigException::class.java) {
            HostPins.of("   ", listOf(primaryPin, backupPin))
        }
    }

    // --- PinningPolicy ---

    @Test
    fun `policy with hosts and a future expiry is valid`() {
        val now = 1_000_000L
        val host = validHost()

        val policy =
            PinningPolicy.create(
                hosts = listOf(host),
                expiresAtEpochMillis = now + oneDayMillis,
                nowEpochMillis = now,
            )

        assertEquals(setOf("api.bank.example"), policy.pinnedHosts)
        assertSame(host, policy.pinsFor("api.bank.example"))
    }

    @Test
    fun `policy with no hosts is rejected`() {
        assertThrows(PinningConfigException::class.java) {
            PinningPolicy.create(
                hosts = emptyList(),
                expiresAtEpochMillis = 2_000_000L,
                nowEpochMillis = 1_000_000L,
            )
        }
    }

    @Test
    fun `policy that is already expired at creation is rejected`() {
        val now = 2_000_000L
        assertThrows(PinningConfigException::class.java) {
            PinningPolicy.create(
                hosts = listOf(validHost()),
                expiresAtEpochMillis = now - oneDayMillis,
                nowEpochMillis = now,
            )
        }
    }

    @Test
    fun `policy expiring exactly now is rejected`() {
        val now = 2_000_000L
        assertThrows(PinningConfigException::class.java) {
            PinningPolicy.create(
                hosts = listOf(validHost()),
                expiresAtEpochMillis = now,
                nowEpochMillis = now,
            )
        }
    }

    @Test
    fun `two hosts with the same name are rejected`() {
        assertThrows(PinningConfigException::class.java) {
            PinningPolicy.create(
                hosts =
                    listOf(
                        HostPins.of("api.bank.example", listOf(primaryPin, backupPin)),
                        HostPins.of("api.bank.example", listOf(primaryPin, thirdPin)),
                    ),
                expiresAtEpochMillis = 2_000_000L,
                nowEpochMillis = 1_000_000L,
            )
        }
    }

    @Test
    fun `isExpired is false before the expiry instant`() {
        val policy = PinningPolicy.create(listOf(validHost()), expiresAtEpochMillis = 100L, nowEpochMillis = 1L)

        assertFalse(policy.isExpired(99L))
    }

    @Test
    fun `isExpired is true at and after the expiry instant`() {
        val policy = PinningPolicy.create(listOf(validHost()), expiresAtEpochMillis = 100L, nowEpochMillis = 1L)

        assertTrue(policy.isExpired(100L))
        assertTrue(policy.isExpired(101L))
    }

    @Test
    fun `pinsFor is null for an unknown host`() {
        val policy = PinningPolicy.create(listOf(validHost()), expiresAtEpochMillis = 100L, nowEpochMillis = 1L)

        assertNull(policy.pinsFor("unknown.example"))
    }
}
