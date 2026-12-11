package com.jdwel.tv

import android.content.Context
import android.content.SharedPreferences

object Prefs {
    private const val NAME = "jd_tv_prefs"

    const val KEY_THEME = "theme"
    const val KEY_TEXT_ZOOM = "text_zoom"
    const val KEY_LANG = "lang"
    const val KEY_BLOCK_ADS = "block_ads"
    const val KEY_NOTIF = "notif"
    const val KEY_REFRESH = "refresh"

    private fun sp(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun getTheme(ctx: Context) = sp(ctx).getString(KEY_THEME, "dark") ?: "dark"
    fun setTheme(ctx: Context, v: String) = sp(ctx).edit().putString(KEY_THEME, v).apply()

    fun getTextZoom(ctx: Context) = sp(ctx).getInt(KEY_TEXT_ZOOM, 115)
    fun setTextZoom(ctx: Context, v: Int) = sp(ctx).edit().putInt(KEY_TEXT_ZOOM, v).apply()

    fun getLang(ctx: Context) = sp(ctx).getString(KEY_LANG, "ar") ?: "ar"
    fun setLang(ctx: Context, v: String) = sp(ctx).edit().putString(KEY_LANG, v).apply()

    fun getBlockAds(ctx: Context) = sp(ctx).getBoolean(KEY_BLOCK_ADS, true)
    fun setBlockAds(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean(KEY_BLOCK_ADS, v).apply()

    fun getNotif(ctx: Context) = sp(ctx).getBoolean(KEY_NOTIF, false)
    fun setNotif(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean(KEY_NOTIF, v).apply()

    fun getRefresh(ctx: Context) = sp(ctx).getInt(KEY_REFRESH, 60)
    fun setRefresh(ctx: Context, v: Int) = sp(ctx).edit().putInt(KEY_REFRESH, v).apply()

    fun resetAll(ctx: Context) {
        sp(ctx).edit().clear().apply()
    }
}
