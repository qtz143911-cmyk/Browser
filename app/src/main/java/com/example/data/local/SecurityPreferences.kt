package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.ai.AutofillProfile
import com.example.data.ai.SecurityMode
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom
import android.util.Base64

private val Context.securityDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "pilottab_security_prefs"
)

data class SecuritySettings(
    val securityMode: SecurityMode = SecurityMode.AUTO_SAFE_PAUSE_SENSITIVE,
    val blockSensitiveFields: Boolean = true,
    val redactPiiInSnapshot: Boolean = true,
    val httpsOnlyAutomation: Boolean = true,
    val highlightBeforeAction: Boolean = true,
    val desktopUserAgent: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val pinLockEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val autofillProfile: AutofillProfile = AutofillProfile()
)

class SecurityPreferencesRepository(private val context: Context) {

    private object Keys {
        val SECURITY_MODE = stringPreferencesKey("security_mode")
        val BLOCK_SENSITIVE = booleanPreferencesKey("block_sensitive_fields")
        val REDACT_PII = booleanPreferencesKey("redact_pii_snapshot")
        val HTTPS_ONLY = booleanPreferencesKey("https_only_automation")
        val HIGHLIGHT_ELEMENTS = booleanPreferencesKey("highlight_before_action")
        val DESKTOP_UA = booleanPreferencesKey("desktop_user_agent")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PIN_ENABLED = booleanPreferencesKey("pin_lock_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val PROFILE_NAME = stringPreferencesKey("profile_name")
        val PROFILE_EMAIL = stringPreferencesKey("profile_email")
        val PROFILE_ORG = stringPreferencesKey("profile_org")
        val PROFILE_ROLE = stringPreferencesKey("profile_role")
    }

    val settingsFlow: Flow<SecuritySettings> = context.securityDataStore.data.map { prefs ->
        val mode = prefs[Keys.SECURITY_MODE]?.let { name ->
            SecurityMode.entries.firstOrNull { it.name == name }
        } ?: SecurityMode.AUTO_SAFE_PAUSE_SENSITIVE

        val theme = prefs[Keys.THEME_MODE]?.let { name ->
            ThemeMode.entries.firstOrNull { it.name == name }
        } ?: ThemeMode.DARK

        SecuritySettings(
            securityMode = mode,
            blockSensitiveFields = prefs[Keys.BLOCK_SENSITIVE] ?: true,
            redactPiiInSnapshot = prefs[Keys.REDACT_PII] ?: true,
            httpsOnlyAutomation = prefs[Keys.HTTPS_ONLY] ?: true,
            highlightBeforeAction = prefs[Keys.HIGHLIGHT_ELEMENTS] ?: true,
            desktopUserAgent = prefs[Keys.DESKTOP_UA] ?: false,
            themeMode = theme,
            pinLockEnabled = prefs[Keys.PIN_ENABLED] ?: false,
            pinHash = prefs[Keys.PIN_HASH].orEmpty(),
            pinSalt = prefs[Keys.PIN_SALT].orEmpty(),
            autofillProfile = AutofillProfile(
                displayName = prefs[Keys.PROFILE_NAME].orEmpty(),
                email = prefs[Keys.PROFILE_EMAIL].orEmpty(),
                organization = prefs[Keys.PROFILE_ORG].orEmpty(),
                roleTitle = prefs[Keys.PROFILE_ROLE].orEmpty()
            )
        )
    }

    suspend fun setSecurityMode(mode: SecurityMode) {
        context.securityDataStore.edit { it[Keys.SECURITY_MODE] = mode.name }
    }

    suspend fun setBlockSensitiveFields(enabled: Boolean) {
        context.securityDataStore.edit { it[Keys.BLOCK_SENSITIVE] = enabled }
    }

    suspend fun setRedactPii(enabled: Boolean) {
        context.securityDataStore.edit { it[Keys.REDACT_PII] = enabled }
    }

    suspend fun setHttpsOnlyAutomation(enabled: Boolean) {
        context.securityDataStore.edit { it[Keys.HTTPS_ONLY] = enabled }
    }

    suspend fun setHighlightBeforeAction(enabled: Boolean) {
        context.securityDataStore.edit { it[Keys.HIGHLIGHT_ELEMENTS] = enabled }
    }

    suspend fun setDesktopUserAgent(enabled: Boolean) {
        context.securityDataStore.edit { it[Keys.DESKTOP_UA] = enabled }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.securityDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun saveAutofillProfile(profile: AutofillProfile) {
        context.securityDataStore.edit {
            it[Keys.PROFILE_NAME] = profile.displayName.trim()
            it[Keys.PROFILE_EMAIL] = profile.email.trim()
            it[Keys.PROFILE_ORG] = profile.organization.trim()
            it[Keys.PROFILE_ROLE] = profile.roleTitle.trim()
        }
    }

    suspend fun enablePinLock(pin: String) {
        val saltBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltBase64 = Base64.encodeToString(saltBytes, Base64.NO_WRAP)
        val hashBase64 = hashPin(pin, saltBase64)
        context.securityDataStore.edit {
            it[Keys.PIN_ENABLED] = true
            it[Keys.PIN_SALT] = saltBase64
            it[Keys.PIN_HASH] = hashBase64
        }
    }

    suspend fun disablePinLock() {
        context.securityDataStore.edit {
            it[Keys.PIN_ENABLED] = false
            it[Keys.PIN_SALT] = ""
            it[Keys.PIN_HASH] = ""
        }
    }

    fun verifyPin(pin: String, storedHash: String, storedSalt: String): Boolean {
        if (storedHash.isBlank() || storedSalt.isBlank()) return false
        val computed = hashPin(pin, storedSalt)
        return MessageDigest.isEqual(
            computed.toByteArray(Charsets.UTF_8),
            storedHash.toByteArray(Charsets.UTF_8)
        )
    }

    private fun hashPin(pin: String, saltBase64: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
        digest.update(salt)
        val hashed = digest.digest(pin.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(hashed, Base64.NO_WRAP)
    }
}
