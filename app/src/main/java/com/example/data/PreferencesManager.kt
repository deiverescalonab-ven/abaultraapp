package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom
import android.util.Base64

private val Context.abaDataStore by preferencesDataStore(name = "aba_ultra_prefs")

class PreferencesManager(private val context: Context) {
    private val keyBiometricEnabled = booleanPreferencesKey("biometric_lock_enabled")
    private val keyNotificationsEnabled = booleanPreferencesKey("notifications_enabled")
    private val keyLastUserEmail = stringPreferencesKey("last_user_email")
    private val keyLastUserName = stringPreferencesKey("last_user_name")
    private val keyLocalAvatarUri = stringPreferencesKey("local_avatar_uri")
    private val keyAppLockHash = stringPreferencesKey("app_lock_hash")
    private val keyAppLockSalt = stringPreferencesKey("app_lock_salt")

    val biometricEnabled: Flow<Boolean> = context.abaDataStore.data.map { it[keyBiometricEnabled] ?: false }
    val notificationsEnabled: Flow<Boolean> = context.abaDataStore.data.map { it[keyNotificationsEnabled] ?: true }
    val lastUserEmail: Flow<String> = context.abaDataStore.data.map { it[keyLastUserEmail] ?: "" }
    val lastUserName: Flow<String> = context.abaDataStore.data.map { it[keyLastUserName] ?: "" }
    val localAvatarUri: Flow<String> = context.abaDataStore.data.map { it[keyLocalAvatarUri] ?: "" }
    val hasAppPasscode: Flow<Boolean> = context.abaDataStore.data.map { !it[keyAppLockHash].isNullOrBlank() }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.abaDataStore.edit { it[keyBiometricEnabled] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.abaDataStore.edit { it[keyNotificationsEnabled] = enabled }
    }

    suspend fun saveLastSignedInUser(name: String, email: String) {
        context.abaDataStore.edit {
            it[keyLastUserName] = name
            it[keyLastUserEmail] = email
        }
    }

    suspend fun saveLocalAvatarUri(uri: String) {
        context.abaDataStore.edit { it[keyLocalAvatarUri] = uri }
    }

    suspend fun setAppPasscode(passcode: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hash = sha256(saltB64, passcode)
        context.abaDataStore.edit {
            it[keyAppLockSalt] = saltB64
            it[keyAppLockHash] = hash
        }
    }

    suspend fun clearAppPasscode() {
        context.abaDataStore.edit {
            it.remove(keyAppLockSalt)
            it.remove(keyAppLockHash)
        }
    }

    private fun sha256(salt: String, value: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$salt:$value".toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }
}
