package com.astv.player.util

import android.content.Context
import android.content.SharedPreferences

/**
 * Stores the logged-in user's connection details locally so the app can
 * restore the session and rebuild an XtreamClient without asking again.
 */
object Session {
    private const val PREFS = "astv_session"
    private const val KEY_HOST = "host"
    private const val KEY_USER = "username"
    private const val KEY_PASS = "password"
    private const val KEY_REMEMBER = "remember"
    private const val KEY_EXPIRE = "expire_date"
    private const val KEY_MAX_CONN = "max_connections"

    private fun prefs(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun save(ctx: Context, host: String, username: String, password: String, remember: Boolean) {
        prefs(ctx).edit()
            .putString(KEY_HOST, host)
            .putString(KEY_USER, username)
            .putString(KEY_PASS, password)
            .putBoolean(KEY_REMEMBER, remember)
            .apply()
    }

    fun saveSubscriptionInfo(ctx: Context, expireDate: String?, maxConnections: String?) {
        prefs(ctx).edit()
            .putString(KEY_EXPIRE, expireDate)
            .putString(KEY_MAX_CONN, maxConnections)
            .apply()
    }

    fun host(ctx: Context): String? = prefs(ctx).getString(KEY_HOST, null)
    fun username(ctx: Context): String? = prefs(ctx).getString(KEY_USER, null)
    fun password(ctx: Context): String? = prefs(ctx).getString(KEY_PASS, null)
    fun expireDate(ctx: Context): String? = prefs(ctx).getString(KEY_EXPIRE, null)
    fun maxConnections(ctx: Context): String? = prefs(ctx).getString(KEY_MAX_CONN, null)
    fun remembered(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_REMEMBER, false)

    fun hasSession(ctx: Context): Boolean =
        remembered(ctx) && !host(ctx).isNullOrBlank() && !username(ctx).isNullOrBlank()

    fun clear(ctx: Context) {
        prefs(ctx).edit().clear().apply()
    }
}
