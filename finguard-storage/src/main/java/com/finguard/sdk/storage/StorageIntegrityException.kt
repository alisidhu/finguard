package com.finguard.sdk.storage

/**
 * Thrown when a stored value cannot be trusted: it failed decryption, was tampered with,
 * or was copied from another key. FinGuard fails closed instead of returning bad data.
 */
class StorageIntegrityException(message: String, cause: Throwable? = null) : SecurityException(message, cause)
