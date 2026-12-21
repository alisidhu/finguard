package com.finguard.sdk.crypto

import com.finguard.sdk.core.Base64Compat
import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.ProviderException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

// Wire format constants. They define payload version 1 and must not change without a new version.
private const val TRANSFORMATION = "AES/GCM/NoPadding"
private const val KEY_DERIVATION_ALGORITHM = "PBKDF2WithHmacSHA256"
private const val KEY_ALGORITHM = "AES"
private const val IV_LENGTH_BYTES = 12
private const val TAG_LENGTH_BITS = 128
private const val PAYLOAD_VERSION: Byte = 1
private const val HEADER_LENGTH_BYTES = 2
private const val MIN_SALT_LENGTH_BYTES = 16

/**
 * AES-GCM encryption with a versioned payload: `version | ivLength | iv | ciphertext+tag`, Base64 encoded.
 *
 * Every failure surfaces as a [CryptoException]; only the exception types crypto providers actually
 * throw are caught, so programming errors are never disguised as security failures.
 */
internal class AESManager(
    private val keyResolver: KeyResolver,
    private val config: CryptoConfig = CryptoConfig(),
    private val random: SecureRandom = SecureRandom(),
) {
    fun encrypt(
        plain: ByteArray,
        associatedData: ByteArray? = null,
    ): ByteArray {
        val secretKey = resolveKey()
        // No IV is supplied: the provider generates a fresh random IV on every call, so nonces never repeat.
        val cipher = Cipher.getInstance(TRANSFORMATION) // nosemgrep: gcm-detection
        val cipherText =
            guarded(::EncryptionFailedException, "AES-GCM encryption failed") {
                cipher.init(Cipher.ENCRYPT_MODE, secretKey)
                associatedData?.let(cipher::updateAAD)
                cipher.doFinal(plain)
            }
        val iv = cipher.iv
        if (iv == null || iv.size != IV_LENGTH_BYTES) {
            throw EncryptionFailedException("Provider returned an invalid IV")
        }
        return Base64Compat.encode(pack(CryptoPayload(version = PAYLOAD_VERSION, iv = iv, cipherText = cipherText)))
    }

    fun decrypt(
        payload: ByteArray,
        associatedData: ByteArray? = null,
    ): ByteArray {
        val (iv, cipherText) = unpack(decodeBase64(payload))
        val secretKey = resolveKey()
        // Decryption reads the IV stored with the ciphertext; IVs are never chosen here for encryption.
        val cipher = Cipher.getInstance(TRANSFORMATION) // nosemgrep: gcm-detection
        return guarded(::DecryptionFailedException, "AES-GCM decryption failed") {
            val spec = GCMParameterSpec(TAG_LENGTH_BITS, iv) // nosemgrep: gcm-detection
            cipher.init(Cipher.DECRYPT_MODE, secretKey, spec)
            associatedData?.let(cipher::updateAAD)
            cipher.doFinal(cipherText)
        }
    }

    fun rotateKey(): SecretKey {
        keyResolver.deleteKey(config.keyAlias)
        return resolveKey()
    }

    fun deriveKeyFromPassword(
        password: CharArray,
        salt: ByteArray,
        iterations: Int = config.pbkdfIterations,
        keyLengthBits: Int = config.keySize,
    ): SecretKey {
        require(password.isNotEmpty()) { "Password must not be empty" }
        require(salt.size >= MIN_SALT_LENGTH_BYTES) { "Salt must be at least $MIN_SALT_LENGTH_BYTES bytes" }
        val keySpec = PBEKeySpec(password, salt, iterations, keyLengthBits)
        try {
            return guarded(::KeyUnavailableException, "Unable to derive key") {
                val keyBytes = SecretKeyFactory.getInstance(KEY_DERIVATION_ALGORITHM).generateSecret(keySpec).encoded
                SecretKeySpec(keyBytes, KEY_ALGORITHM)
            }
        } finally {
            keySpec.clearPassword()
        }
    }

    fun generateSalt(lengthBytes: Int = MIN_SALT_LENGTH_BYTES): ByteArray {
        require(lengthBytes >= MIN_SALT_LENGTH_BYTES) { "Salt must be at least $MIN_SALT_LENGTH_BYTES bytes" }
        return ByteArray(lengthBytes).also(random::nextBytes)
    }

    private fun resolveKey(): SecretKey =
        guarded(::KeyUnavailableException, "Key unavailable") { keyResolver.getOrCreateKey(config.keyAlias) }

    private fun decodeBase64(payload: ByteArray): ByteArray {
        if (payload.isEmpty()) throw DecryptionFailedException("Empty payload")
        return try {
            Base64Compat.decode(payload)
        } catch (ex: IllegalArgumentException) {
            throw DecryptionFailedException("Invalid Base64 payload", ex)
        }
    }

    private fun pack(payload: CryptoPayload): ByteArray =
        ByteBuffer
            .allocate(HEADER_LENGTH_BYTES + payload.iv.size + payload.cipherText.size)
            .put(payload.version)
            .put(payload.iv.size.toByte())
            .put(payload.iv)
            .put(payload.cipherText)
            .array()

    private fun unpack(input: ByteArray): Pair<ByteArray, ByteArray> {
        if (input.size <= HEADER_LENGTH_BYTES + IV_LENGTH_BYTES) throw DecryptionFailedException("Payload too small")
        val buffer = ByteBuffer.wrap(input)
        val version = buffer.get()
        val ivLength = buffer.get().toInt()
        if (version != PAYLOAD_VERSION || ivLength != IV_LENGTH_BYTES) {
            throw DecryptionFailedException("Unsupported payload header")
        }
        val iv = ByteArray(ivLength).also(buffer::get)
        val cipherText = ByteArray(buffer.remaining()).also(buffer::get)
        return iv to cipherText
    }

    /**
     * Runs [block], translating provider failures into the given [CryptoException] type.
     * [CryptoException]s already thrown by collaborators pass through unchanged.
     */
    private inline fun <T> guarded(
        failure: (String, Throwable?) -> CryptoException,
        message: String,
        block: () -> T,
    ): T =
        try {
            block()
        } catch (ex: GeneralSecurityException) {
            throw failure(message, ex)
        } catch (ex: ProviderException) {
            throw failure(message, ex)
        }
}
