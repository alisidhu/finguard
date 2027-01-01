package com.finguard.sdk.network

import okhttp3.HttpUrl

/**
 * Refuses cleartext (http) URLs before a request is sent, so a banking call can never travel
 * unencrypted, even if an endpoint is misconfigured or an attacker rewrites an https URL to http.
 *
 * This complements [TlsConfig]: [TlsConfig] sets the floor for TLS connections that do happen,
 * while [CleartextGuard] refuses the non-TLS case outright.
 *
 * Usage:
 * ```kotlin
 * CleartextGuard.requireEncrypted(request.url) // throws on http, returns on https
 * ```
 */
object CleartextGuard {
    /**
     * Allows [url] through only when it is https.
     *
     * @throws CleartextBlockedException if [url] uses the cleartext http scheme.
     */
    fun requireEncrypted(url: HttpUrl) {
        if (!url.isHttps) {
            throw CleartextBlockedException(url.host)
        }
    }
}
