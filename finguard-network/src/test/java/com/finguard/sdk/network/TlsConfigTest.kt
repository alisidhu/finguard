package com.finguard.sdk.network

import okhttp3.TlsVersion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

/**
 * Behaviour and attack tests for [TlsConfig]: the default floor offers only modern TLS, raising
 * the floor narrows it further, and any attempt to floor below TLS 1.2 is refused.
 */
class TlsConfigTest {
    @Test
    fun `the default floor offers only TLS 1_2 and 1_3`() {
        val versions = TlsConfig().connectionSpec().tlsVersions

        assertEquals(setOf(TlsVersion.TLS_1_2, TlsVersion.TLS_1_3), versions?.toSet())
    }

    @Test
    fun `a TLS 1_3 floor offers only TLS 1_3`() {
        val versions = TlsConfig(TlsVersion.TLS_1_3).connectionSpec().tlsVersions

        assertEquals(setOf(TlsVersion.TLS_1_3), versions?.toSet())
    }

    @Test
    fun `the connection spec never offers a deprecated TLS version`() {
        val versions = TlsConfig().connectionSpec().tlsVersions.orEmpty()

        assertFalse(versions.contains(TlsVersion.TLS_1_1))
        assertFalse(versions.contains(TlsVersion.TLS_1_0))
        assertFalse(versions.contains(TlsVersion.SSL_3_0))
    }

    @Test
    fun `a TLS 1_0 floor is refused`() {
        assertThrows(TlsConfigException::class.java) {
            TlsConfig(TlsVersion.TLS_1_0)
        }
    }

    @Test
    fun `a TLS 1_1 floor is refused`() {
        assertThrows(TlsConfigException::class.java) {
            TlsConfig(TlsVersion.TLS_1_1)
        }
    }

    @Test
    fun `an SSL 3_0 floor is refused`() {
        assertThrows(TlsConfigException::class.java) {
            TlsConfig(TlsVersion.SSL_3_0)
        }
    }
}
