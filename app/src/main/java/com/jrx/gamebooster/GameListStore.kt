package com.jrx.gamebooster

import android.content.Context

object GameListStore {
    private const val PREFS = "jrx_games"
    private const val KEY_GAMES = "games"

    fun list(context: Context): List<String> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.getStringSet(KEY_GAMES, emptySet())!!.toList().sorted()
    }

    fun add(context: Context, packageName: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val set = prefs.getStringSet(KEY_GAMES, emptySet())!!.toMutableSet()
        set.add(packageName)
        prefs.edit().putStringSet(KEY_GAMES, set).apply()
    }

    fun remove(context: Context, packageName: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val set = prefs.getStringSet(KEY_GAMES, emptySet())!!.toMutableSet()
        set.remove(packageName)
        prefs.edit().putStringSet(KEY_GAMES, set).apply()
    }
}

/** Crosshair appearance, persisted so the overlay reads the same values the settings UI writes. */
object CrosshairPrefs {
    private const val PREFS = "jrx_crosshair"
    private const val KEY_SIZE = "size"       // dp, 10..60
    private const val KEY_OPACITY = "opacity" // 0..100
    private const val KEY_COLOR = "color"     // ARGB int

    fun size(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_SIZE, 24)

    fun opacity(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_OPACITY, 80)

    fun color(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt(KEY_COLOR, androidx.core.content.ContextCompat.getColor(context, R.color.crosshair_red))

    fun set(context: Context, size: Int, opacity: Int, color: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt(KEY_SIZE, size)
            .putInt(KEY_OPACITY, opacity)
            .putInt(KEY_COLOR, color)
            .apply()
    }
}
