package com.finguard.sdk.network

/**
 * Renders a [CertificatePin] in the `sha256/<base64>` form OkHttp's `CertificatePinner`
 * expects for a SHA-256 Subject Public Key Info pin.
 *
 * This is kept apart from [OkHttpCertificatePinnerFactory] so the wire format carries no
 * OkHttp dependency and can be tested on its own.
 */
internal object OkHttpPinFormat {
    /**
     * The algorithm label OkHttp requires in front of the Base64 digest. A protocol constant,
     * not configuration: changing it would stop OkHttp from recognising the pin.
     */
    const val SHA256_PIN_PREFIX = "sha256/"

    /** Returns [pin] as the `sha256/<base64>` string OkHttp pins are configured with. */
    fun pinString(pin: CertificatePin): String = SHA256_PIN_PREFIX + pin.base64
}
