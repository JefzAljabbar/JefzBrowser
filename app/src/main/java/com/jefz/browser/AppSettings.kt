package com.jefz.browser

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class AppTheme(val label: String) { BLACK("Black"), DARK("Dark"), WHITE("White"), LIQUID("Liquid Glass") }

class Pref<T : Any>(private val sp: SharedPreferences, private val key: String, default: T) {
    var value: T by mutableStateOf(read(default))
        private set

    @Suppress("UNCHECKED_CAST")
    private fun read(def: T): T = when (def) {
        is Boolean -> sp.getBoolean(key, def) as T
        is Int -> sp.getInt(key, def) as T
        else -> (sp.getString(key, def.toString()) ?: def.toString()) as T
    }

    fun set(v: T) {
        value = v
        val e = sp.edit()
        when (v) {
            is Boolean -> e.putBoolean(key, v)
            is Int -> e.putInt(key, v)
            else -> e.putString(key, v.toString())
        }
        e.apply()
    }
}

class AppSettings(ctx: Context) {
    private val sp = ctx.getSharedPreferences("jefz_settings", Context.MODE_PRIVATE)
    val theme = Pref(sp, "theme", AppTheme.LIQUID.name)
    val blockAds = Pref(sp, "block_ads", true)
    val blockPopups = Pref(sp, "block_popups", true)
    val blockRedirects = Pref(sp, "block_redirects", true)
    val antiDetect = Pref(sp, "anti_detect", true)
    val thirdPartyCookies = Pref(sp, "cookies_3p", true)
    val forceDark = Pref(sp, "force_dark", false)
    val searchEngine = Pref(sp, "search", "google")
    val connections = Pref(sp, "connections", 8)

    val appTheme: AppTheme
        get() = runCatching { AppTheme.valueOf(theme.value) }.getOrDefault(AppTheme.LIQUID)
}
