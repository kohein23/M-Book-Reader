package com.example.einkreader.data

import android.content.Context
import android.content.SharedPreferences

/** All app settings + stats live in one SharedPreferences file. */
object Prefs {
    fun prefs(c: Context): SharedPreferences =
        c.applicationContext.getSharedPreferences("einkreader_prefs", Context.MODE_PRIVATE)

    fun warm(c: Context) = prefs(c).getBoolean("warm", false)
    fun setWarm(c: Context, v: Boolean) = prefs(c).edit().putBoolean("warm", v).apply()

    fun immersive(c: Context) = prefs(c).getBoolean("immersive", true)
    fun setImmersive(c: Context, v: Boolean) = prefs(c).edit().putBoolean("immersive", v).apply()

    fun flash(c: Context) = prefs(c).getBoolean("flash", true)
    fun setFlash(c: Context, v: Boolean) = prefs(c).edit().putBoolean("flash", v).apply()

    fun fontSp(c: Context) =
        prefs(c).getInt("font_sp", if (c.resources.configuration.smallestScreenWidthDp >= 600) 22 else 18)
    fun setFontSp(c: Context, v: Int) = prefs(c).edit().putInt("font_sp", v).apply()

    fun serif(c: Context) = prefs(c).getBoolean("serif", true)
    fun setSerif(c: Context, v: Boolean) = prefs(c).edit().putBoolean("serif", v).apply()

    fun spacing(c: Context) = prefs(c).getFloat("spacing", 1.3f)
    fun setSpacing(c: Context, v: Float) = prefs(c).edit().putFloat("spacing", v).apply()

    fun currentBook(c: Context): String? = prefs(c).getString("current_book", null)
    fun setCurrentBook(c: Context, id: String?) = prefs(c).edit().putString("current_book", id).apply()

    fun pagesRead(c: Context) = prefs(c).getLong("stat_pages", 0L)
    fun addPages(c: Context, n: Long) =
        prefs(c).edit().putLong("stat_pages", pagesRead(c) + n).apply()

    fun secondsRead(c: Context) = prefs(c).getLong("stat_seconds", 0L)
    fun addSeconds(c: Context, n: Long) =
        prefs(c).edit().putLong("stat_seconds", secondsRead(c) + n).apply()
}
