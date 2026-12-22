package com.finguard.sdk.network

import okhttp3.CertificatePinner

/**
 * Maps a validated [PinningPolicy] to an OkHttp [CertificatePinner].
 *
 * This is the only place FinGuard touches OkHttp's pinning types. [PinningPolicy] stays a
 * plain, framework-free value object that is cheap to build and test; this factory adapts it
 * to the concrete pinner OkHttp installs on a client.
 *
 * Each host's pins are registered under the host's name exactly as configured, so OkHttp's
 * own wildcard patterns are honoured: a host named `*.bank.example` pins every direct
 * subdomain, and `**.bank.example` pins subdomains at any depth. A plain hostname pins only
 * that exact host.
 *
 * The factory maps configuration only; it does not decide when pinning is enforced. A caller
 * checks [PinningPolicy.isExpired] before using the returned pinner and stops pinning once a
 * policy has lapsed, rather than risk locking users out with stale pins.
 *
 * Usage:
 * ```kotlin
 * val pinner = CertificatePinnerFactory.fromPolicy(policy)
 * val client = OkHttpClient.Builder().certificatePinner(pinner).build()
 * ```
 */
object CertificatePinnerFactory {
    /**
     * Builds a [CertificatePinner] that pins every host in [policy] to its configured pins.
     *
     * The policy has already rejected malformed pins and hosts without a backup pin at
     * construction time, so this method only translates and never re-validates.
     *
     * @param policy the validated pinning configuration to translate.
     * @return a [CertificatePinner] carrying one entry per pin, grouped by host.
     */
    fun fromPolicy(policy: PinningPolicy): CertificatePinner {
        val builder = CertificatePinner.Builder()
        for (hostname in policy.pinnedHosts) {
            val hostPins = policy.pinsFor(hostname) ?: continue
            for (pin in hostPins.pins) {
                builder.add(hostname, pin.okHttpPinSyntax)
            }
        }
        return builder.build()
    }
}
