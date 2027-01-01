package com.finguard.sdk.network

/**
 * Thrown when a [TlsConfig] is built with a TLS floor below TLS 1.2 (TLS 1.1, TLS 1.0 or
 * SSL 3.0).
 *
 * It is an [IllegalArgumentException] because a weak TLS floor is a programming error in the
 * integrating app, not a runtime condition. FinGuard rejects it at configuration time so the
 * mistake surfaces in tests, never as a banking connection that silently negotiates a
 * deprecated, breakable protocol in production.
 *
 * Usage:
 * ```kotlin
 * try {
 *     TlsConfig(minimumTlsVersion = TlsVersion.TLS_1_0)
 * } catch (ex: TlsConfigException) {
 *     // raise the floor to TLS 1.2 or 1.3 before shipping
 * }
 * ```
 */
class TlsConfigException(
    message: String,
    cause: Throwable? = null,
) : IllegalArgumentException(message, cause)
