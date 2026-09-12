package com.example.smartchat.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.smartchat.util.Constants
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = Constants.DATASTORE_NAME
)

@Singleton
class TokenDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val darkKey = booleanPreferencesKey("dark_mode")
    private val notificationsKey = booleanPreferencesKey("notifications_enabled")
    val darkMode = context.dataStore.data.map { it[darkKey] }
    val notificationsEnabled = context.dataStore.data.map { it[notificationsKey] ?: true }
    suspend fun setDarkMode(enabled: Boolean) { context.dataStore.edit { it[darkKey] = enabled } }
    suspend fun setNotificationsEnabled(enabled: Boolean) { context.dataStore.edit { it[notificationsKey] = enabled } }
    private val accessTokenKey = stringPreferencesKey(Constants.KEY_ACCESS_TOKEN)
    private val userIdKey = stringPreferencesKey(Constants.KEY_USER_ID)
    private val emailKey = stringPreferencesKey(Constants.KEY_EMAIL)
    private val displayNameKey = stringPreferencesKey(Constants.KEY_DISPLAY_NAME)

    val userId: Flow<String?> = context.dataStore.data.map { it[userIdKey] }
    suspend fun saveSession(userId: String) {
        context.dataStore.edit { prefs ->
            prefs.remove(accessTokenKey)
            prefs[userIdKey] = userId
            prefs.remove(emailKey)
            prefs.remove(displayNameKey)
        }
    }

    suspend fun clear() {
        context.dataStore.edit {
            it.remove(accessTokenKey); it.remove(userIdKey); it.remove(emailKey); it.remove(displayNameKey)
        }
    }
}
