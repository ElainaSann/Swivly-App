package com.silokusuma.swivly.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.swivlyDataStore: DataStore<Preferences> by preferencesDataStore(name = "swivly_prefs")

class SessionManager(private val context: Context) {

    companion object {
        private val KEY_TOKEN = stringPreferencesKey("auth_token")
        private val KEY_USER_ID = longPreferencesKey("user_id")
        private val KEY_USER_NAME = stringPreferencesKey("user_name")
        private val KEY_USERNAME = stringPreferencesKey("username")
        private val KEY_AVATAR_URL = stringPreferencesKey("avatar_url")
        private val KEY_ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        private val KEY_PUSH_TIPS_ENABLED = booleanPreferencesKey("push_tips_enabled")
    }

    val tokenFlow: Flow<String?> = context.swivlyDataStore.data.map { it[KEY_TOKEN] }
    val onboardingDoneFlow: Flow<Boolean> = context.swivlyDataStore.data.map { it[KEY_ONBOARDING_DONE] ?: false }
    val userIdFlow: Flow<Long> = context.swivlyDataStore.data.map { it[KEY_USER_ID] ?: 0L }
    val userNameFlow: Flow<String> = context.swivlyDataStore.data.map { it[KEY_USER_NAME] ?: "" }
    val notificationsEnabledFlow: Flow<Boolean> = context.swivlyDataStore.data.map { it[KEY_PUSH_TIPS_ENABLED] ?: true }

    suspend fun getToken(): String? = tokenFlow.first()

    suspend fun saveSession(
        token: String,
        userId: Long,
        name: String,
        username: String,
        avatarUrl: String?
    ) {
        context.swivlyDataStore.edit { prefs ->
            prefs[KEY_TOKEN] = token
            prefs[KEY_USER_ID] = userId
            prefs[KEY_USER_NAME] = name
            prefs[KEY_USERNAME] = username
            if (avatarUrl != null) {
                prefs[KEY_AVATAR_URL] = avatarUrl
            } else {
                prefs.remove(KEY_AVATAR_URL)
            }
        }
    }

    suspend fun updateCachedProfile(name: String, username: String, avatarUrl: String?) {
        context.swivlyDataStore.edit { prefs ->
            prefs[KEY_USER_NAME] = name
            prefs[KEY_USERNAME] = username
            if (avatarUrl != null) {
                prefs[KEY_AVATAR_URL] = avatarUrl
            } else {
                prefs.remove(KEY_AVATAR_URL)
            }
        }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        context.swivlyDataStore.edit { prefs ->
            prefs[KEY_ONBOARDING_DONE] = done
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.swivlyDataStore.edit { prefs ->
            prefs[KEY_PUSH_TIPS_ENABLED] = enabled
        }
    }

    suspend fun clearSession() {
        context.swivlyDataStore.edit { prefs ->
            prefs.remove(KEY_TOKEN)
            prefs.remove(KEY_USER_ID)
            prefs.remove(KEY_USER_NAME)
            prefs.remove(KEY_USERNAME)
            prefs.remove(KEY_AVATAR_URL)
        }
    }
}
