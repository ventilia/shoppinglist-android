package com.example.shoppinglist.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.firstOrNull
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CookieManager @Inject constructor(@ApplicationContext private val context: Context) {
    companion object {
        private const val COOKIE_PREFS_NAME = "cookie_prefs"
        private val COOKIE_KEY = stringPreferencesKey("auth_cookie")
    }

    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = COOKIE_PREFS_NAME)
    private val dataStore: DataStore<Preferences> = context.dataStore

    suspend fun saveCookie(cookie: String) {

        dataStore.edit { preferences ->
            preferences[COOKIE_KEY] = extractAuthTokenCookie(cookie)
        }
    }

    suspend fun clearCookie() {
        dataStore.edit { preferences ->
            preferences.remove(COOKIE_KEY)
        }
    }

    suspend fun getCookie(): String? {
        return dataStore.data.firstOrNull()?.get(COOKIE_KEY)
    }


    private fun extractAuthTokenCookie(cookieHeader: String): String {

        return cookieHeader.split(",")
            .map { it.trim() }
            .firstOrNull { it.startsWith("auth_token=") }
            ?.substringBefore(";")
            ?: cookieHeader.substringBefore(";")
    }
}