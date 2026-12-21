package com.finguard.sdk.storage

/**
 * Raw persistence layer underneath [EncryptedStorageService].
 * Implementations only ever see hashed key names and ciphertext.
 */
internal interface StorageBackend {
    fun put(
        key: String,
        value: String,
    )

    fun get(key: String): String?

    fun remove(key: String)

    fun clearAll()
}
