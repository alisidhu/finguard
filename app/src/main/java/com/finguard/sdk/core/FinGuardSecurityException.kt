package com.finguard.sdk.core

/**
 * Base type for every security failure FinGuard reports: unavailable keys, failed
 * authentication of encrypted data, and tampered storage.
 *
 * Modules extend it so callers can handle all security failures with one precise catch,
 * without catching unrelated runtime errors.
 */
open class FinGuardSecurityException(
    message: String,
    cause: Throwable? = null,
) : SecurityException(message, cause)
