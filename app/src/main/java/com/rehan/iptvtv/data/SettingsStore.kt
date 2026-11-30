package com.rehan.iptvtv.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** Stores login, favourites and player settings on the TV (app-private storage). */
class SettingsStore(context: Context) {
    private val ds = context.applicationContext.dataStore

    private val keyServer = stringPreferencesKey("server")
    private val keyUser = stringPreferencesKey("username")
    private val keyPass = stringPreferencesKey("password")
    private val keyFormat = stringPreferencesKey("live_format")
    private val keyFavs = stringSetPreferencesKey("favorites")
    private val keyAccStatus = stringPreferencesKey("acc_status")
    private val keyAccExp = stringPreferencesKey("acc_exp")
    private val keyAccMax = stringPreferencesKey("acc_max")
    private val keyAccActive = stringPreferencesKey("acc_active")

    /** Last account info the server returned, so a saved login can open instantly offline/when the panel is busy. */
    val cachedAccount: Flow<AccountInfo?> = ds.data.map { p ->
        val status = p[keyAccStatus] ?: return@map null
        AccountInfo(
            status = status,
            expiresAt = p[keyAccExp]?.toLongOrNull(),
            maxConnections = p[keyAccMax] ?: "?",
            activeConnections = p[keyAccActive] ?: "?",
        )
    }

    suspend fun saveAccount(a: AccountInfo) {
        ds.edit {
            it[keyAccStatus] = a.status
            if (a.expiresAt != null) it[keyAccExp] = a.expiresAt.toString() else it.remove(keyAccExp)
            it[keyAccMax] = a.maxConnections
            it[keyAccActive] = a.activeConnections
        }
    }

    /** Full credentials, only when the user is logged in. */
    val credentials: Flow<Credentials?> = ds.data.map { p ->
        val s = p[keyServer]
        val u = p[keyUser]
        val pw = p[keyPass]
        if (s != null && u != null && pw != null) Credentials(s, u, pw) else null
    }

    /** Server + username kept after logout, to prefill the login form. */
    val lastLogin: Flow<Credentials?> = ds.data.map { p ->
        val s = p[keyServer]
        val u = p[keyUser]
        if (s != null && u != null) Credentials(s, u, "") else null
    }

    /** "ts" (MPEG-TS) or "m3u8" (HLS) */
    val liveFormat: Flow<String> = ds.data.map { it[keyFormat] ?: "ts" }

    val favorites: Flow<Set<String>> = ds.data.map { it[keyFavs] ?: emptySet() }

    suspend fun saveCredentials(c: Credentials) {
        ds.edit {
            it[keyServer] = c.server
            it[keyUser] = c.username
            it[keyPass] = c.password
        }
    }

    suspend fun clearPassword() {
        ds.edit { it.remove(keyPass) }
    }

    suspend fun setLiveFormat(format: String) {
        ds.edit { it[keyFormat] = format }
    }

    suspend fun toggleFavorite(streamId: String) {
        ds.edit {
            val current = it[keyFavs] ?: emptySet()
            it[keyFavs] = if (streamId in current) current - streamId else current + streamId
        }
    }
}
