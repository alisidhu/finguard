package com.finguard.sdk.network

/**
 * Thrown when a [PinningPolicy] is built from invalid configuration: a malformed pin,
 * a host without the mandatory backup pin, or an expiry that is not in the future.
 *
 * It is an [IllegalArgumentException] because an invalid policy is a programming error in
 * the integrating app. FinGuard rejects it at configuration time so the mistake surfaces in
 * tests, never as a connection that silently fails to pin in production.
 *
 * Usage:
 * ```kotlin
 * try {
 *     PinningPolicy.create(hosts, expiresAtEpochMillis = tomorrow)
 * } catch (ex: PinningConfigException) {
 *     // fix the pins or expiry before shipping
 * }
 * ```
 */
class PinningConfigException(
    message: String,
    cause: Throwable? = null,
) : IllegalArgumentException(message, cause)
