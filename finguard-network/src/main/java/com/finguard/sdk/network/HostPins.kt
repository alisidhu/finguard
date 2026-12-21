package com.finguard.sdk.network

/**
 * The set of certificate pins trusted for one host.
 *
 * A backup pin is mandatory: every host must carry at least [MINIMUM_PINS_PER_HOST]
 * distinct pins, so rotating the server certificate to its backup key never locks users
 * out of the app. Duplicate pins are collapsed before the count is checked, so two copies
 * of the same pin do not satisfy the backup requirement.
 *
 * Build one with [of].
 */
class HostPins private constructor(
    val hostname: String,
    val pins: List<CertificatePin>,
) {
    companion object {
        /**
         * Minimum distinct pins per host. One pin matches the live certificate; at least one
         * more is the backup key the server can rotate to without a client update.
         */
        const val MINIMUM_PINS_PER_HOST = 2

        /**
         * Builds a [HostPins] for [hostname] from [base64Pins].
         *
         * @throws PinningConfigException if the hostname is blank, any pin is malformed, or
         *   fewer than [MINIMUM_PINS_PER_HOST] distinct pins are supplied.
         */
        fun of(
            hostname: String,
            base64Pins: List<String>,
        ): HostPins {
            if (hostname.isBlank()) {
                throw PinningConfigException("Host name must not be blank")
            }
            val distinctPins = base64Pins.map(CertificatePin::parse).distinct()
            if (distinctPins.size < MINIMUM_PINS_PER_HOST) {
                throw PinningConfigException(
                    "Host '$hostname' needs at least $MINIMUM_PINS_PER_HOST distinct pins " +
                        "(a primary and a backup) but had ${distinctPins.size}",
                )
            }
            return HostPins(hostname, distinctPins)
        }
    }
}
