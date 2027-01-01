package com.finguard.sdk.network

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Behaviour and attack tests for [CleartextGuard]: https is allowed, http is refused, and the
 * refusal never leaks the path or query of the blocked URL.
 */
class CleartextGuardTest {
    @Test
    fun `an https url is allowed`() {
        // Does not throw.
        CleartextGuard.requireEncrypted("https://api.bank.example/transfer".toHttpUrl())
    }

    @Test
    fun `a cleartext http url is refused`() {
        assertThrows(CleartextBlockedException::class.java) {
            CleartextGuard.requireEncrypted("http://api.bank.example/transfer".toHttpUrl())
        }
    }

    @Test
    fun `the refusal names the host but never the path or query`() {
        val exception =
            assertThrows(CleartextBlockedException::class.java) {
                CleartextGuard.requireEncrypted(
                    "http://api.bank.example/transfer?otp=123456&token=secret".toHttpUrl(),
                )
            }

        val message = exception.message.orEmpty()
        assertTrue(message.contains("api.bank.example"))
        assertFalse(message.contains("otp"))
        assertFalse(message.contains("123456"))
        assertFalse(message.contains("token"))
        assertFalse(message.contains("secret"))
    }
}
