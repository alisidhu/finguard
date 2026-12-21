package com.finguard.sdk.storage

import com.finguard.sdk.core.CryptoService
import com.finguard.sdk.core.FinGuardSecurityException
import com.finguard.sdk.core.LogLevel
import com.finguard.sdk.core.LoggingConfig
import com.finguard.sdk.core.StorageService
import java.security.MessageDigest

private const val KEY_NAMESPACE = "finguard.storage.v1:"
private const val SEPARATOR: Byte = 0
private const val HEX_CHARS = "0123456789abcdef"

/**
 * Encrypted key value storage.
 *
 * - Values are encrypted with the supplied [CryptoService] (AES-GCM, Android Keystore in production).
 * - Key names are stored as SHA-256 digests, so the backing file does not reveal what is stored.
 * - Each plaintext is prefixed with its key name before encryption and checked on read,
 *   so ciphertext copied from one entry to another is rejected.
 */
internal class EncryptedStorageService(
    private val crypto: CryptoService,
    private val backend: StorageBackend,
    private val logging: LoggingConfig = LoggingConfig(),
) : StorageService {
    override fun save(
        key: String,
        value: ByteArray,
    ) {
        requireValidKey(key)
        val keyBytes = key.toByteArray(Charsets.UTF_8)
        val bound = ByteArray(keyBytes.size + 1 + value.size)
        keyBytes.copyInto(bound)
        bound[keyBytes.size] = SEPARATOR
        value.copyInto(bound, destinationOffset = keyBytes.size + 1)
        try {
            val cipher = crypto.encrypt(bound)
            backend.put(hashKey(key), String(cipher, Charsets.US_ASCII))
        } finally {
            bound.fill(0)
        }
        log(LogLevel.DEBUG, "Stored ${value.size} bytes")
    }

    override fun load(key: String): ByteArray? {
        requireValidKey(key)
        val stored = backend.get(hashKey(key)) ?: return null
        val plain =
            try {
                crypto.decrypt(stored.toByteArray(Charsets.US_ASCII))
            } catch (ex: FinGuardSecurityException) {
                log(LogLevel.WARN, "Rejected stored value that failed decryption")
                throw StorageIntegrityException("Stored value failed decryption", ex)
            }
        try {
            val keyBytes = key.toByteArray(Charsets.UTF_8)
            val bindingMatches =
                plain.size > keyBytes.size &&
                    plain[keyBytes.size] == SEPARATOR &&
                    MessageDigest.isEqual(plain.copyOfRange(0, keyBytes.size), keyBytes)
            if (!bindingMatches) {
                log(LogLevel.WARN, "Rejected stored value bound to a different key")
                throw StorageIntegrityException("Stored value does not belong to this key")
            }
            return plain.copyOfRange(keyBytes.size + 1, plain.size)
        } finally {
            plain.fill(0)
        }
    }

    override fun clear(key: String) {
        requireValidKey(key)
        backend.remove(hashKey(key))
    }

    override fun clearAll() {
        backend.clearAll()
        log(LogLevel.INFO, "Cleared all secure storage entries")
    }

    private fun requireValidKey(key: String) {
        require(key.isNotBlank()) { "Storage key must not be blank" }
    }

    private fun hashKey(key: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest((KEY_NAMESPACE + key).toByteArray(Charsets.UTF_8))
        val hex = StringBuilder(digest.size * 2)
        for (b in digest) {
            val v = b.toInt() and 0xFF
            hex.append(HEX_CHARS[v ushr 4]).append(HEX_CHARS[v and 0x0F])
        }
        return hex.toString()
    }

    private fun log(
        level: LogLevel,
        message: String,
    ) {
        if (logging.level.priority <= level.priority) {
            logging.logger.log(level, message)
        }
    }
}
