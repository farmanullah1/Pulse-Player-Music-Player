package com.pulse.player.data.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Hardware-backed encrypted storage for sensitive credentials (such as the user's Gemini API key).
 * Backed by Android Keystore AES256-GCM MasterKey and EncryptedSharedPreferences ("pulse_secure_settings").
 */
class SecureApiKeyStore internal constructor(
    private val backendFactory: () -> SecureKeyValueBackend
) {
    constructor(context: Context) : this({
        EncryptedPrefsBackend(context.applicationContext)
    })

    internal interface SecureKeyValueBackend {
        fun getString(key: String): String?
        fun putString(key: String, value: String?)
    }

    private class EncryptedPrefsBackend(private val context: Context) : SecureKeyValueBackend {
        private val prefs: SharedPreferences by lazy {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        }

        override fun getString(key: String): String? = prefs.getString(key, null)

        override fun putString(key: String, value: String?) {
            val editor = prefs.edit()
            if (value == null) editor.remove(key) else editor.putString(key, value)
            editor.apply()
        }
    }

    private val backend: SecureKeyValueBackend by lazy(backendFactory)
    private val _apiKey = MutableStateFlow<String?>(null)

    @Volatile
    private var loaded = false

    val apiKeyFlow: StateFlow<String?> = _apiKey.asStateFlow()

    suspend fun getApiKey(): String = withContext(Dispatchers.IO) {
        val current = runCatching { backend.getString(KEY_GEMINI_API)?.trim().orEmpty() }.getOrDefault("")
        loaded = true
        _apiKey.value = current.ifBlank { null }
        current
    }

    suspend fun setApiKey(key: String) = withContext(Dispatchers.IO) {
        val trimmed = key.trim()
        runCatching {
            if (trimmed.isBlank()) {
                backend.putString(KEY_GEMINI_API, null)
            } else {
                backend.putString(KEY_GEMINI_API, trimmed)
            }
        }
        loaded = true
        _apiKey.value = trimmed.ifBlank { null }
    }

    fun hasLoaded(): Boolean = loaded

    companion object {
        const val PREFS_NAME = "pulse_secure_settings"
        const val KEY_GEMINI_API = "gemini_api_key"
    }
}
