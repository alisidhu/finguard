package com.finguard.sdk.network

import okhttp3.CertificatePinner

/**
 * Builds an OkHttp [CertificatePinner] from a validated [PinningPolicy].
 *
 * The policy has already guaranteed that every host carries a mandatory backup pin and that
 * the policy is not expired (see [PinningPolicy.create]), so this step only translates the
 * policy into OkHttp's configuration: each host's pins are added under that host's name,
 * including wildcard patterns such as `*.bank.example`, which OkHttp matches against one
 * subdomain level.
 *
 * Expiry is not encoded here because `CertificatePinner` has no notion of it; callers check
 * [PinningPolicy.isExpired] and stop pinning once a policy has lapsed.
 *
 * Usage:
 * ```kotlin
 * val pinner = OkHttpCertificatePinnerFactory.create(policy)
 * val client = OkHttpClient.Builder().certificatePinner(pinner).build()
 * ```
 */
object OkHttpCertificatePinnerFactory {
    /**
     * Maps [policy] onto an OkHttp [CertificatePinner] whose pins mirror the policy's hosts.
     *
     * @param policy a validated pinning policy.
     * @return a [CertificatePinner] that pins each configured host to its SHA-256 pins.
     */
    fun create(policy: PinningPolicy): CertificatePinner {
        val builder = CertificatePinner.Builder()
        for (hostname in policy.pinnedHosts) {
            val hostPins = policy.pinsFor(hostname) ?: continue
            for (pin in hostPins.pins) {
                builder.add(hostname, OkHttpPinFormat.pinString(pin))
            }
        }
        return builder.build()
    }
}
