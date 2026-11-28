package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.karobarDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "karobar_preferences",
)

data class UserPreferencesState(
    val localUserId: String? = null,
    val isDarkTheme: Boolean = false,
    val isBalanceHidden: Boolean = false,
    val useNepaliNumbering: Boolean = true,
    val isNepaliMode: Boolean = false,
    val useBsCalendar: Boolean = false,
    val isBiometricEnabled: Boolean = false,
    val biometricAccountType: String? = null,
    val biometricAccountId: String? = null,
    val biometricAccountName: String? = null,
    val biometricAccountEmail: String? = null,
    val biometricPromptDismissed: Boolean = false,
)

class KarobarPreferences(private val context: Context) {
    private object Keys {
        val LOCAL_USER_ID = stringPreferencesKey("local_user_id")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val BALANCE_HIDDEN = booleanPreferencesKey("balance_hidden")
        val NEPALI_NUMBERING = booleanPreferencesKey("nepali_numbering")
        val NEPALI_MODE = booleanPreferencesKey("nepali_mode")
        val USE_BS_CALENDAR = booleanPreferencesKey("use_bs_calendar")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val BIOMETRIC_ACCOUNT_TYPE = stringPreferencesKey("biometric_account_type")
        val BIOMETRIC_ACCOUNT_ID = stringPreferencesKey("biometric_account_id")
        val BIOMETRIC_ACCOUNT_NAME = stringPreferencesKey("biometric_account_name")
        val BIOMETRIC_ACCOUNT_EMAIL = stringPreferencesKey("biometric_account_email")
        val BIOMETRIC_PROMPT_DISMISSED = booleanPreferencesKey("biometric_prompt_dismissed")
    }

    val preferencesFlow: Flow<UserPreferencesState> = context.karobarDataStore.data.map { prefs ->
        UserPreferencesState(
            localUserId = prefs[Keys.LOCAL_USER_ID]?.takeIf { it.isNotBlank() },
            isDarkTheme = prefs[Keys.DARK_THEME] ?: false,
            isBalanceHidden = prefs[Keys.BALANCE_HIDDEN] ?: false,
            useNepaliNumbering = prefs[Keys.NEPALI_NUMBERING] ?: true,
            isNepaliMode = prefs[Keys.NEPALI_MODE] ?: false,
            useBsCalendar = prefs[Keys.USE_BS_CALENDAR] ?: false,
            isBiometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            biometricAccountType = prefs[Keys.BIOMETRIC_ACCOUNT_TYPE]?.takeIf { it.isNotBlank() },
            biometricAccountId = prefs[Keys.BIOMETRIC_ACCOUNT_ID]?.takeIf { it.isNotBlank() },
            biometricAccountName = prefs[Keys.BIOMETRIC_ACCOUNT_NAME]?.takeIf { it.isNotBlank() },
            biometricAccountEmail = prefs[Keys.BIOMETRIC_ACCOUNT_EMAIL]?.takeIf { it.isNotBlank() },
            biometricPromptDismissed = prefs[Keys.BIOMETRIC_PROMPT_DISMISSED] ?: false,
        )
    }

    suspend fun setLocalUserId(userId: String?) {
        context.karobarDataStore.edit { prefs ->
            if (userId.isNullOrBlank()) {
                prefs.remove(Keys.LOCAL_USER_ID)
            } else {
                prefs[Keys.LOCAL_USER_ID] = userId
            }
        }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.karobarDataStore.edit { prefs ->
            prefs[Keys.DARK_THEME] = enabled
        }
    }

    suspend fun setBalanceHidden(hidden: Boolean) {
        context.karobarDataStore.edit { prefs ->
            prefs[Keys.BALANCE_HIDDEN] = hidden
        }
    }

    suspend fun setUseNepaliNumbering(enabled: Boolean) {
        context.karobarDataStore.edit { prefs ->
            prefs[Keys.NEPALI_NUMBERING] = enabled
        }
    }

    suspend fun setNepaliMode(enabled: Boolean) {
        context.karobarDataStore.edit { prefs ->
            prefs[Keys.NEPALI_MODE] = enabled
        }
    }

    suspend fun setUseBsCalendar(enabled: Boolean) {
        context.karobarDataStore.edit { prefs ->
            prefs[Keys.USE_BS_CALENDAR] = enabled
        }
    }

    suspend fun setBiometricConfig(
        enabled: Boolean,
        accountType: String?,
        accountId: String?,
        accountName: String?,
        accountEmail: String?,
    ) {
        context.karobarDataStore.edit { prefs ->
            prefs[Keys.BIOMETRIC_ENABLED] = enabled
            if (enabled && !accountType.isNullOrBlank() && !accountId.isNullOrBlank()) {
                prefs[Keys.BIOMETRIC_ACCOUNT_TYPE] = accountType
                prefs[Keys.BIOMETRIC_ACCOUNT_ID] = accountId
                if (!accountName.isNullOrBlank()) {
                    prefs[Keys.BIOMETRIC_ACCOUNT_NAME] = accountName.take(80)
                } else {
                    prefs.remove(Keys.BIOMETRIC_ACCOUNT_NAME)
                }
                if (!accountEmail.isNullOrBlank()) {
                    prefs[Keys.BIOMETRIC_ACCOUNT_EMAIL] = accountEmail.take(160)
                } else {
                    prefs.remove(Keys.BIOMETRIC_ACCOUNT_EMAIL)
                }
                prefs[Keys.BIOMETRIC_PROMPT_DISMISSED] = true
            } else if (!enabled) {
                prefs.remove(Keys.BIOMETRIC_ACCOUNT_TYPE)
                prefs.remove(Keys.BIOMETRIC_ACCOUNT_ID)
                prefs.remove(Keys.BIOMETRIC_ACCOUNT_NAME)
                prefs.remove(Keys.BIOMETRIC_ACCOUNT_EMAIL)
            }
        }
    }

    suspend fun setBiometricPromptDismissed(dismissed: Boolean) {
        context.karobarDataStore.edit { prefs ->
            prefs[Keys.BIOMETRIC_PROMPT_DISMISSED] = dismissed
        }
    }
}
