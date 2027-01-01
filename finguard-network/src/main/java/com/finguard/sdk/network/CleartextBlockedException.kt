package com.finguard.sdk.network

/**
 * Thrown when a request targets a cleartext (http) URL, which FinGuard refuses to send so that
 * credentials, tokens or transfer details can never leave the device unencrypted.
 *
 * The message carries only the [host], never the full URL, so a blocked request cannot leak a
 * path, query string or token into a log or crash report.
 *
 * Usage:
 * ```kotlin
 * try {
 *     CleartextGuard.requireEncrypted(url)
 * } catch (ex: CleartextBlockedException) {
 *     // the endpoint was http; use https
 * }
 * ```
 */
class CleartextBlockedException(
    host: String,
) : IllegalStateException("Refusing a cleartext http request to '$host'; FinGuard requires https")
