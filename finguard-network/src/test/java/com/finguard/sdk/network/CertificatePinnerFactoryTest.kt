package com.finguard.sdk.network

import okhttp3.CertificatePinner
import okhttp3.tls.HeldCertificate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import javax.net.ssl.SSLPeerUnverifiedException

/**
 * Behaviour and attack tests for [CertificatePinnerFactory].
 *
 * The tests drive the real OkHttp [CertificatePinner]: a self-signed [HeldCertificate]
 * stands in for a server certificate, and [CertificatePinner.check] enforces the mapped
 * pins. A request to a pinned host presenting a different certificate must fail closed,
 * which is the whole point of pinning.
 */
class CertificatePinnerFactoryTest {
    private val oneDayMillis = 24L * 60 * 60 * 1000
    private val now = 1_000_000L

    private val trusted = HeldCertificate.Builder().build()
    private val attacker = HeldCertificate.Builder().build()
    private val backup = HeldCertificate.Builder().build()

    /** The Base64 SHA-256 Subject Public Key Info pin for a certificate, without OkHttp's marker. */
    private fun pinBase64(certificate: HeldCertificate): String =
        CertificatePinner.pin(certificate.certificate).removePrefix(CertificatePin.OKHTTP_SHA256_PIN_MARKER)

    private fun policyFor(
        hostname: String,
        vararg leaves: HeldCertificate,
    ): PinningPolicy =
        PinningPolicy.create(
            hosts = listOf(HostPins.of(hostname, leaves.map(::pinBase64))),
            expiresAtEpochMillis = now + oneDayMillis,
            nowEpochMillis = now,
        )

    @Test
    fun `configured host accepts its own certificate`() {
        val pinner = CertificatePinnerFactory.fromPolicy(policyFor("api.bank.example", trusted, backup))

        // Does not throw: the trusted certificate matches a configured pin.
        pinner.check("api.bank.example", listOf(trusted.certificate))
    }

    @Test
    fun `configured host rejects an unpinned certificate`() {
        val pinner = CertificatePinnerFactory.fromPolicy(policyFor("api.bank.example", trusted, backup))

        assertThrows(SSLPeerUnverifiedException::class.java) {
            pinner.check("api.bank.example", listOf(attacker.certificate))
        }
    }

    @Test
    fun `each host is pinned only to its own certificates`() {
        val hostA = HostPins.of("api.bank.example", listOf(pinBase64(trusted), pinBase64(backup)))
        val hostB = HostPins.of("api.other.example", listOf(pinBase64(attacker), pinBase64(backup)))
        val pinner =
            CertificatePinnerFactory.fromPolicy(
                PinningPolicy.create(listOf(hostA, hostB), now + oneDayMillis, now),
            )

        // Host A trusts `trusted`, not `attacker`.
        pinner.check("api.bank.example", listOf(trusted.certificate))
        assertThrows(SSLPeerUnverifiedException::class.java) {
            pinner.check("api.bank.example", listOf(attacker.certificate))
        }
        // Host B trusts `attacker`, not `trusted`.
        pinner.check("api.other.example", listOf(attacker.certificate))
        assertThrows(SSLPeerUnverifiedException::class.java) {
            pinner.check("api.other.example", listOf(trusted.certificate))
        }
    }

    @Test
    fun `wildcard host pins direct subdomains but not the apex`() {
        val pinner = CertificatePinnerFactory.fromPolicy(policyFor("*.bank.example", trusted, backup))

        // A direct subdomain is pinned, so the wrong certificate fails closed.
        assertThrows(SSLPeerUnverifiedException::class.java) {
            pinner.check("login.bank.example", listOf(attacker.certificate))
        }
        // The matching certificate still passes on that subdomain.
        pinner.check("login.bank.example", listOf(trusted.certificate))
        // The bare apex is not covered by a single-label wildcard, so no pin is enforced.
        pinner.check("bank.example", listOf(attacker.certificate))
    }

    @Test
    fun `every configured pin is mapped into the pinner`() {
        val pinner = CertificatePinnerFactory.fromPolicy(policyFor("api.bank.example", trusted, backup))

        // One pin per configured leaf (primary and mandatory backup).
        assertEquals(2, pinner.pins.size)
    }
}
