package com.finguard.sdk.storage

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

internal class SharedPreferencesBackend(
    context: Context,
    fileName: String,
) : StorageBackend {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(fileName, Context.MODE_PRIVATE)

    override fun put(
        key: String,
        value: String,
    ) {
        prefs.edit { putString(key, value) }
    }

    override fun get(key: String): String? = prefs.getString(key, null)

    override fun remove(key: String) {
        prefs.edit { remove(key) }
    }

    override fun clearAll() {
        prefs.edit { clear() }
    }
}
