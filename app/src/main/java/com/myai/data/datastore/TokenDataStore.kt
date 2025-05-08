package com.myai.data.datastore

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

object TokenDataStore {
    private const val DATASTORE_NAME = "user_prefs"
    private val Context.dataStore by preferencesDataStore(name = DATASTORE_NAME)
    private val KEY_TOKEN = stringPreferencesKey("jwt_token")

    suspend fun saveToken(context: Context, token: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_TOKEN] = token
        }
    }

    fun getTokenFlow(context: Context): Flow<String?> =
        context.dataStore.data.map { prefs ->
            prefs[KEY_TOKEN]
        }

    suspend fun clearToken(context: Context) {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_TOKEN)
        }
    }
}
