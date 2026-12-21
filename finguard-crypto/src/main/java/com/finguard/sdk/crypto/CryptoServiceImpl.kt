package com.finguard.sdk.crypto

import com.finguard.sdk.core.CryptoService
import com.finguard.sdk.core.LogLevel
import com.finguard.sdk.core.LoggingConfig
import com.finguard.sdk.core.log

internal class CryptoServiceImpl(
    private val aesManager: AESManager,
    private val logging: LoggingConfig,
) : CryptoService {
    override fun encrypt(
        input: ByteArray,
        associatedData: ByteArray?,
    ): ByteArray {
        val cipher = aesManager.encrypt(input, associatedData)
        logging.log(LogLevel.DEBUG, "Encrypted ${input.size} bytes")
        return cipher
    }

    override fun decrypt(
        input: ByteArray,
        associatedData: ByteArray?,
    ): ByteArray {
        val plain = aesManager.decrypt(input, associatedData)
        logging.log(LogLevel.DEBUG, "Decrypted ${plain.size} bytes")
        return plain
    }
}
