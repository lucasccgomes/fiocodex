package br.com.fiocodex.app.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class StoredSession(
    val serverUrl: String,
    val token: String,
    val deviceId: String,
    val expiresAt: String
)

class SecureSessionStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    fun saveSession(session: StoredSession) {
        val encryptedToken = encryptString(session.token)
        prefs.edit()
            .putString(KEY_SERVER_URL, session.serverUrl)
            .putString(KEY_TOKEN_ENC, encryptedToken)
            .putString(KEY_DEVICE_ID, session.deviceId)
            .putString(KEY_EXPIRES_AT, session.expiresAt)
            .putBoolean(KEY_DEMO_MODE, false)
            .apply()
    }

    fun loadSession(): StoredSession? {
        val url = prefs.getString(KEY_SERVER_URL, null) ?: return null
        val encToken = prefs.getString(KEY_TOKEN_ENC, null) ?: return null
        val token = runCatching { decryptString(encToken) }.getOrNull() ?: return null
        if (token.isBlank()) return null
        return StoredSession(
            serverUrl = url,
            token = token,
            deviceId = prefs.getString(KEY_DEVICE_ID, "").orEmpty(),
            expiresAt = prefs.getString(KEY_EXPIRES_AT, "").orEmpty()
        )
    }

    fun clearSession() {
        prefs.edit()
            .remove(KEY_TOKEN_ENC)
            .remove(KEY_DEVICE_ID)
            .remove(KEY_EXPIRES_AT)
            .remove(KEY_CACHED_STATE_ENC)
            .apply()
    }

    fun lastServerUrl(): String = prefs.getString(KEY_SERVER_URL, "").orEmpty()

    fun saveCachedState(state: AppStateResponse) {
        val encoded = json.encodeToString(state)
        val encrypted = runCatching { encryptString(encoded) }.getOrNull() ?: return
        prefs.edit().putString(KEY_CACHED_STATE_ENC, encrypted).apply()
    }

    fun loadCachedState(): AppStateResponse? {
        val encrypted = prefs.getString(KEY_CACHED_STATE_ENC, null) ?: return null
        val decoded = runCatching { decryptString(encrypted) }.getOrNull() ?: return null
        return runCatching { json.decodeFromString<AppStateResponse>(decoded) }.getOrNull()
    }

    fun saveThemePreference(theme: ThemePreference) {
        prefs.edit().putString(KEY_THEME, theme.storageValue).apply()
    }

    fun loadThemePreference(): ThemePreference {
        return ThemePreference.fromStorage(prefs.getString(KEY_THEME, null))
    }

    fun saveBiometricsRequired(required: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRICS, required).apply()
    }

    fun loadBiometricsRequired(): Boolean {
        return prefs.getBoolean(KEY_BIOMETRICS, true)
    }

    fun saveDemoMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DEMO_MODE, enabled).apply()
    }

    fun loadDemoMode(): Boolean {
        return prefs.getBoolean(KEY_DEMO_MODE, false)
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun encryptString(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(1 + iv.size + cipherBytes.size)
        combined[0] = iv.size.toByte()
        System.arraycopy(iv, 0, combined, 1, iv.size)
        System.arraycopy(cipherBytes, 0, combined, 1 + iv.size, cipherBytes.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decryptString(encoded: String): String {
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        require(combined.size > 13) { "Dados criptografados inválidos." }
        val ivLength = combined[0].toInt() and 0xFF
        val iv = combined.copyOfRange(1, 1 + ivLength)
        val cipherBytes = combined.copyOfRange(1 + ivLength, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "fiocodex_device_token_aes_gcm_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val PREFS_NAME = "fiocodex_secure_prefs"
        private const val KEY_SERVER_URL = "server_url"
        private const val KEY_TOKEN_ENC = "token_enc"
        private const val KEY_DEVICE_ID = "device_id"
        private const val KEY_EXPIRES_AT = "expires_at"
        private const val KEY_CACHED_STATE_ENC = "cached_state_enc"
        private const val KEY_THEME = "theme_pref"
        private const val KEY_BIOMETRICS = "biometrics_required"
        private const val KEY_DEMO_MODE = "demo_mode"
    }
}
