package com.finguard.sdk.storage

import android.content.Context
import com.finguard.sdk.core.CryptoService
import com.finguard.sdk.core.FinGuardBuilder
import com.finguard.sdk.core.LoggingConfig
import com.finguard.sdk.core.StorageService

private const val DEFAULT_FILE_NAME = "finguard_secure_storage"

/**
 * Public factory for the encrypted [StorageService].
 * Java/Kotlin friendly: call `StorageInstaller.create(context, crypto)`.
 */
object StorageInstaller {
    @JvmStatic
    @JvmOverloads
    fun create(
        context: Context,
        crypto: CryptoService,
        fileName: String = DEFAULT_FILE_NAME,
        logging: LoggingConfig = LoggingConfig(),
    ): StorageService =
        EncryptedStorageService(
            crypto = crypto,
            backend = SharedPreferencesBackend(context, fileName),
            logging = logging,
        )
}

/**
 * Registers encrypted storage with the FinGuardBuilder.
 * Pass the same [CryptoService] you use elsewhere, or a dedicated one with its own key alias.
 */
fun FinGuardBuilder.withStorage(
    context: Context,
    crypto: CryptoService,
    fileName: String = DEFAULT_FILE_NAME,
): FinGuardBuilder =
    withService(StorageService::class.java) { securityConfig ->
        StorageInstaller.create(
            context = context,
            crypto = crypto,
            fileName = fileName,
            logging = securityConfig.logging,
        )
    }
