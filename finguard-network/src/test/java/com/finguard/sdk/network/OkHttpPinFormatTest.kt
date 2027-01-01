package com.finguard.sdk.network

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Tests for [OkHttpPinFormat], the pure mapping from a [CertificatePin] to the
 * `sha256/<base64>` pin string OkHttp expects. These tests carry no OkHttp dependency so the
 * wire format is locked down on its own, independently of the OkHttp adapter that consumes it.
 */
class OkHttpPinFormatTest {
    // Base64 of a 32 byte SHA-256 digest (a valid pin).
    private val pin = "47DEQpj8HBSa+/TImW+5JCeuQeRkm5NMpJWZG3hSuFU="

    @Test
    fun `pin string prefixes the base64 with the sha256 algorithm label`() {
        assertEquals(
            "sha256/$pin",
            OkHttpPinFormat.pinString(CertificatePin.parse(pin)),
        )
    }

    @Test
    fun `sha256 prefix is the label OkHttp requires`() {
        assertEquals("sha256/", OkHttpPinFormat.SHA256_PIN_PREFIX)
    }
}
