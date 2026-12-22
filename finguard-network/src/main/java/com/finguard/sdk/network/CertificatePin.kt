package com.finguard.sdk.network

import com.finguard.sdk.core.Base64Compat

/**
 * A single certificate pin: the Base64 of a SHA-256 hash of a server certificate's
 * Subject Public Key Info (the same shape OkHttp's `CertificatePinner` expects).
 *
 * Build one with [parse]; it rejects anything that is not valid Base64 of exactly
 * [SHA256_PIN_SIZE_BYTES] bytes, so a malformed pin fails at configuration time instead
 * of silently never matching a real certificate.
 *
 * Usage:
 * ```kotlin
 * val pin = CertificatePin.parse("47DEQpj8HBSa+/TImW+5JCeuQeRkm5NMpJWZG3hSuFU=")
 * ```
 */
class CertificatePin private constructor(
    val base64: String,
) {
    /**
     * This pin rendered in OkHttp's `CertificatePinner` syntax: the [OKHTTP_SHA256_PIN_MARKER]
     * algorithm marker followed by the Base64 hash, for example `sha256/47DEQpj8HBSa...`.
     *
     * OkHttp expects pins in exactly this shape, so the network adapter maps a pin straight to
     * this string instead of re-deriving the format in two places.
     */
    val okHttpPinSyntax: String
        get() = OKHTTP_SHA256_PIN_MARKER + base64

    override fun equals(other: Any?): Boolean = other is CertificatePin && other.base64 == base64

    override fun hashCode(): Int = base64.hashCode()

    override fun toString(): String = "CertificatePin($base64)"

    companion object {
        /** A SHA-256 digest is always 32 bytes; a pin that decodes to any other length is invalid. */
        const val SHA256_PIN_SIZE_BYTES = 32

        /**
         * OkHttp renders a SHA-256 Subject Public Key Info pin with this literal marker. It is a
         * wire-format constant from OkHttp's pin syntax, not a tunable, so it stays a named constant.
         */
        const val OKHTTP_SHA256_PIN_MARKER = "sha256/"

        /**
         * Parses [base64Pin] into a validated [CertificatePin].
         *
         * @throws PinningConfigException if the value is blank, is not valid Base64, or does
         *   not decode to exactly [SHA256_PIN_SIZE_BYTES] bytes.
         */
        fun parse(base64Pin: String): CertificatePin {
            if (base64Pin.isBlank()) {
                throw PinningConfigException("Certificate pin must not be blank")
            }
            val decoded =
                try {
                    Base64Compat.decode(base64Pin.toByteArray(Charsets.US_ASCII))
                } catch (ex: IllegalArgumentException) {
                    throw PinningConfigException("Certificate pin is not valid Base64: $base64Pin", ex)
                }
            if (decoded.size != SHA256_PIN_SIZE_BYTES) {
                throw PinningConfigException(
                    "Certificate pin must decode to $SHA256_PIN_SIZE_BYTES bytes but was ${decoded.size}",
                )
            }
            return CertificatePin(base64Pin)
        }
    }
}
