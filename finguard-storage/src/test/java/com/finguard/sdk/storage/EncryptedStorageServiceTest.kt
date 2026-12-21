package com.finguard.sdk.storage

import com.finguard.sdk.core.CryptoService
import com.finguard.sdk.core.FinGuardSecurityException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

private class InMemoryBackend : StorageBackend {
    val entries = linkedMapOf<String, String>()

    override fun put(
        key: String,
        value: String,
    ) {
        entries[key] = value
    }

    override fun get(key: String): String? = entries[key]

    override fun remove(key: String) {
        entries.remove(key)
    }

    override fun clearAll() {
        entries.clear()
    }
}

/** Real AES-GCM with a fixed in-memory key, so tests exercise genuine authenticated encryption. */
private class TestAesCrypto : CryptoService {
    private val key = SecretKeySpec(ByteArray(32) { it.toByte() }, "AES")
    private val random = SecureRandom()

    override fun encrypt(
        input: ByteArray,
        associatedData: ByteArray?,
    ): ByteArray {
        val iv = ByteArray(12).also { random.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        associatedData?.let(cipher::updateAAD)
        return Base64.getEncoder().encode(iv + cipher.doFinal(input))
    }

    override fun decrypt(
        input: ByteArray,
        associatedData: ByteArray?,
    ): ByteArray {
        try {
            val raw = Base64.getDecoder().decode(input)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, raw.copyOfRange(0, 12)))
            associatedData?.let(cipher::updateAAD)
            return cipher.doFinal(raw.copyOfRange(12, raw.size))
        } catch (ex: GeneralSecurityException) {
            // Mirrors the CryptoService contract: authentication failures are FinGuardSecurityException.
            throw FinGuardSecurityException("decryption failed", ex)
        }
    }
}

class EncryptedStorageServiceTest {
    private val backend = InMemoryBackend()
    private val storage = EncryptedStorageService(TestAesCrypto(), backend)

    @Test
    fun `save then load returns original value`() {
        val value = "4111-session-token".toByteArray()
        storage.save("auth.token", value)

        assertArrayEquals(value, storage.load("auth.token"))
    }

    @Test
    fun `missing key returns null`() {
        assertNull(storage.load("never.saved"))
    }

    @Test
    fun `key names and values are not stored in plaintext`() {
        storage.save("account.iban", "AE070331234567890123456".toByteArray())

        val (storedKey, storedValue) = backend.entries.entries.single()
        assertFalse(storedKey.contains("account"))
        assertEquals(64, storedKey.length)
        assertFalse(storedValue.contains("AE0703"))
    }

    @Test
    fun `ciphertext copied to another key is rejected`() {
        storage.save("user.pin.hash", "victim".toByteArray())
        storage.save("user.nickname", "attacker".toByteArray())
        val pinEntry = backend.entries.keys.first()
        val nicknameEntry = backend.entries.keys.last()

        backend.entries[nicknameEntry] = backend.entries.getValue(pinEntry)

        assertThrows(StorageIntegrityException::class.java) { storage.load("user.nickname") }
    }

    @Test
    fun `tampered ciphertext is rejected`() {
        storage.save("limits.daily", "5000".toByteArray())
        val entry = backend.entries.keys.single()
        val original = backend.entries.getValue(entry)
        val flipped = if (original[10] == 'A') 'B' else 'A'
        backend.entries[entry] = original.substring(0, 10) + flipped + original.substring(11)

        assertThrows(StorageIntegrityException::class.java) { storage.load("limits.daily") }
    }

    @Test
    fun `empty value round trips`() {
        storage.save("flags.empty", ByteArray(0))

        assertArrayEquals(ByteArray(0), storage.load("flags.empty"))
    }

    @Test
    fun `clear removes only the given key`() {
        storage.save("a", "1".toByteArray())
        storage.save("b", "2".toByteArray())

        storage.clear("a")

        assertNull(storage.load("a"))
        assertArrayEquals("2".toByteArray(), storage.load("b"))
    }

    @Test
    fun `clearAll wipes every entry`() {
        storage.save("a", "1".toByteArray())
        storage.save("b", "2".toByteArray())

        storage.clearAll()

        assertTrue(backend.entries.isEmpty())
    }

    @Test
    fun `blank key is rejected`() {
        assertThrows(IllegalArgumentException::class.java) { storage.save(" ", "x".toByteArray()) }
    }
}
