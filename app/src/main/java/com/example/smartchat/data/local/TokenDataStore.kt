package com.example.smartchat.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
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
    private val accessTokenKey = stringPreferencesKey(Constants.KEY_ACCESS_TOKEN)
    private val userIdKey = stringPreferencesKey(Constants.KEY_USER_ID)
    private val emailKey = stringPreferencesKey(Constants.KEY_EMAIL)
    private val displayNameKey = stringPreferencesKey(Constants.KEY_DISPLAY_NAME)

    val accessToken: Flow<String?> = context.dataStore.data.map { it[accessTokenKey] }
    val userId: Flow<String?> = context.dataStore.data.map { it[userIdKey] }
    val email: Flow<String?> = context.dataStore.data.map { it[emailKey] }
    val displayName: Flow<String?> = context.dataStore.data.map { it[displayNameKey] }

    val isLoggedIn: Flow<Boolean> = accessToken.map { !it.isNullOrBlank() }

    suspend fun saveSession(token: String, userId: String, email: String, displayName: String) {
        context.dataStore.edit { prefs ->
            prefs[accessTokenKey] = token
            prefs[userIdKey] = userId
            prefs[emailKey] = email
            prefs[displayNameKey] = displayName
        }
    }

    suspend fun getAccessToken(): String? =
        context.dataStore.data.map { it[accessTokenKey] }.first()

    suspend fun clear() {
        context.dataStore.edit { it.clear() }
    }
}
