package com.finguard.sdk.crypto

import com.finguard.sdk.core.FinGuardSecurityException

sealed class CryptoException(message: String, cause: Throwable? = null) : FinGuardSecurityException(message, cause)

class KeyUnavailableException(message: String, cause: Throwable? = null) : CryptoException(message, cause)

class EncryptionFailedException(message: String, cause: Throwable? = null) : CryptoException(message, cause)

class DecryptionFailedException(message: String, cause: Throwable? = null) : CryptoException(message, cause)
