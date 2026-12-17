package com.pulse.player.data.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import com.pulse.player.data.errorlog.LogSanitizer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SecureApiKeyStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private class InMemorySecureBackend : SecureApiKeyStore.SecureKeyValueBackend {
        private val map = linkedMapOf<String, String>()
        override fun getString(key: String): String? = map[key]
        override fun putString(key: String, value: String?) {
            if (value == null) map.remove(key) else map[key] = value
        }
    }

    @Test
    fun setGeminiApiKey_storesInSecureStoreAndNotInDataStore() = runTest {
        val prefsFile = tempFolder.newFile("pulse_settings_test.preferences_pb").apply { delete() }
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) { prefsFile }
        val backend = InMemorySecureBackend()
        val secureStore = SecureApiKeyStore { backend }
        val settings = SettingsStore(dataStore, secureStore)

        val secretKey = "AIzaSyTestSecretKey_0123456789abcdefghijk"
        settings.setGeminiApiKey("  $secretKey  ")

        assertEquals(secretKey, settings.effectiveGeminiApiKey())
        assertEquals(secretKey, settings.geminiApiKey.first())
        assertEquals(secretKey, backend.getString(SecureApiKeyStore.KEY_GEMINI_API))

        val prefs = dataStore.data.first()
        assertFalse(prefs.contains(SettingsKeys.legacyGeminiApiKey))
        if (prefsFile.exists()) {
            assertFalse(
                "Plaintext API key must not be persisted in DataStore file",
                prefsFile.readText().contains(secretKey)
            )
        }
    }

    @Test
    fun legacyPlaintextKeyInDataStore_migratesOnceAndIsDeletedFromDataStore() = runTest {
        val prefsFile = tempFolder.newFile("pulse_legacy_test.preferences_pb").apply { delete() }
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) { prefsFile }
        val legacySecret = "AIzaSyLegacyPlaintextKey_0123456789abcdef"
        dataStore.edit { it[SettingsKeys.legacyGeminiApiKey] = legacySecret }

        val backend = InMemorySecureBackend()
        val secureStore = SecureApiKeyStore { backend }
        val settings = SettingsStore(dataStore, secureStore)

        assertEquals(legacySecret, settings.effectiveGeminiApiKey())
        assertEquals(legacySecret, backend.getString(SecureApiKeyStore.KEY_GEMINI_API))
        assertEquals(legacySecret, settings.geminiApiKey.first())

        val prefsAfter = dataStore.data.first()
        assertFalse(prefsAfter.contains(SettingsKeys.legacyGeminiApiKey))
        assertNull(prefsAfter[SettingsKeys.legacyGeminiApiKey])

        // Clearing key removes it from secure storage too
        settings.setGeminiApiKey("")
        assertEquals("", settings.effectiveGeminiApiKey())
        assertNull(settings.geminiApiKey.first())
        assertNull(backend.getString(SecureApiKeyStore.KEY_GEMINI_API))
    }

    @Test
    fun logSanitizer_redactsStandardAndHyphenTrailingGoogleApiKeys() {
        val standardKey = "AIzaSyA1B2C3D4E5F6G7H8I9J0K1L2M3N4O5P6Q"
        val hyphenEndingKey = "AIzaSyA1B2C3D4E5F6G7H8I9J0K1L2M3N4O5P6-"
        val raw = "HTTP 403 key=$standardKey header x-goog-api-key: $hyphenEndingKey"

        val sanitized = LogSanitizer.sanitizeText(raw)
        assertFalse(sanitized.contains(standardKey))
        assertFalse(sanitized.contains(hyphenEndingKey))
        assertTrue(sanitized.contains("[REDACTED_KEY]") || sanitized.contains("[REDACTED_SECRET]"))
    }
}
