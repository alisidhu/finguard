package com.finguard.sdk.network

import okhttp3.ConnectionSpec
import okhttp3.TlsVersion

/**
 * Transport TLS configuration: the lowest TLS version FinGuard will negotiate.
 *
 * The floor is secure by default (TLS 1.2) and cannot be lowered below it. A value of TLS 1.1,
 * TLS 1.0 or SSL 3.0 is refused at construction with a [TlsConfigException], because those
 * versions have known weaknesses and a banking app must never fall back to them. An app may
 * raise the floor to TLS 1.3 but never drop it, so there is deliberately no opt out.
 *
 * [connectionSpec] turns the floor into an OkHttp [ConnectionSpec] drawn from OkHttp's modern,
 * strong-cipher profile, ready to install on an `OkHttpClient`.
 *
 * Usage:
 * ```kotlin
 * val spec = TlsConfig().connectionSpec() // offers TLS 1.2 and 1.3 only
 * val client = OkHttpClient.Builder().connectionSpecs(listOf(spec)).build()
 * ```
 */
data class TlsConfig(
    val minimumTlsVersion: TlsVersion = TlsVersion.TLS_1_2,
) {
    init {
        if (minimumTlsVersion !in ALLOWED_FLOORS) {
            throw TlsConfigException(
                "Minimum TLS version must be one of $ALLOWED_FLOORS but was $minimumTlsVersion",
            )
        }
    }

    /**
     * Builds an OkHttp [ConnectionSpec] that offers only the TLS versions at or above
     * [minimumTlsVersion], using OkHttp's modern cipher suite profile.
     */
    fun connectionSpec(): ConnectionSpec =
        ConnectionSpec
            .Builder(ConnectionSpec.MODERN_TLS)
            .tlsVersions(*enabledTlsVersions().toTypedArray())
            .build()

    private fun enabledTlsVersions(): List<TlsVersion> =
        when (minimumTlsVersion) {
            TlsVersion.TLS_1_3 -> listOf(TlsVersion.TLS_1_3)
            else -> listOf(TlsVersion.TLS_1_2, TlsVersion.TLS_1_3) // floor is TLS 1.2
        }

    companion object {
        /**
         * The only TLS versions a banking client may floor at. A floor below TLS 1.2 is refused,
         * so deprecated protocols can never be negotiated.
         */
        val ALLOWED_FLOORS = setOf(TlsVersion.TLS_1_2, TlsVersion.TLS_1_3)
    }
}
