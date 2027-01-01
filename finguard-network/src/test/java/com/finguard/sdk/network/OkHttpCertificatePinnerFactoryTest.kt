package com.finguard.sdk.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for [OkHttpCertificatePinnerFactory], which maps a validated [PinningPolicy] onto an
 * OkHttp `CertificatePinner`.
 *
 * Assertions use only OkHttp's public API: `CertificatePinner.pins`, each `Pin.matchesHostname`,
 * and `Pin.toString()`, which renders a pin as its `sha256/<base64>` wire form.
 */
class OkHttpCertificatePinnerFactoryTest {
    // Base64 of distinct 32 byte SHA-256 digests (valid pins).
    private val primaryPin = "47DEQpj8HBSa+/TImW+5JCeuQeRkm5NMpJWZG3hSuFU="
    private val backupPin = "RJipDtKpvdbjun3xZl08F1QoAWr4ZTzjzjzjzjzjzjQ="
    private val otherPrimaryPin = "YWJjZGVmZ2hpamtsbW5vcHFyc3R1dnd4eXowMTIzNDU="
    private val otherBackupPin = "Zm9vYmFyYmF6cXV4MDEyMzQ1Njc4OWFiY2RlZmdoaWo="

    private val now = 1_000_000L
    private val future = now + 24L * 60 * 60 * 1000

    private fun policyOf(vararg hosts: HostPins): PinningPolicy =
        PinningPolicy.create(hosts.toList(), expiresAtEpochMillis = future, nowEpochMillis = now)

    @Test
    fun `every pin of a host is applied to that host`() {
        val pinner =
            OkHttpCertificatePinnerFactory.create(
                policyOf(HostPins.of("api.bank.example", listOf(primaryPin, backupPin))),
            )

        assertEquals(2, pinner.pins.size)
        assertTrue(pinner.pins.all { it.matchesHostname("api.bank.example") })
        assertEquals(
            setOf("sha256/$primaryPin", "sha256/$backupPin"),
            pinner.pins.map { it.toString() }.toSet(),
        )
    }

    @Test
    fun `pins are kept separate per host`() {
        val pinner =
            OkHttpCertificatePinnerFactory.create(
                policyOf(
                    HostPins.of("api.bank.example", listOf(primaryPin, backupPin)),
                    HostPins.of("pay.bank.example", listOf(otherPrimaryPin, otherBackupPin)),
                ),
            )

        assertEquals(4, pinner.pins.size)
        assertEquals(
            setOf("sha256/$primaryPin", "sha256/$backupPin"),
            pinner.pins.filter { it.matchesHostname("api.bank.example") }.map { it.toString() }.toSet(),
        )
        assertEquals(
            setOf("sha256/$otherPrimaryPin", "sha256/$otherBackupPin"),
            pinner.pins.filter { it.matchesHostname("pay.bank.example") }.map { it.toString() }.toSet(),
        )
    }

    @Test
    fun `wildcard host pins match a single subdomain level but not the apex`() {
        val pinner =
            OkHttpCertificatePinnerFactory.create(
                policyOf(HostPins.of("*.bank.example", listOf(primaryPin, backupPin))),
            )

        assertTrue(pinner.pins.all { it.matchesHostname("api.bank.example") })
        assertFalse(pinner.pins.any { it.matchesHostname("bank.example") })
        assertFalse(pinner.pins.any { it.matchesHostname("a.b.bank.example") })
    }
}
