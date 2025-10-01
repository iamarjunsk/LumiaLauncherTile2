package com.example.lumialaunchertile.manager

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

class SettingsManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("lumia_launcher_settings", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_ACCENT_COLOR = "accent_color"
        private const val KEY_TILE_GAP = "tile_gap"
        private const val DEFAULT_ACCENT_COLOR = 0xFF0078D7 // Windows Phone blue
        private const val DEFAULT_TILE_GAP = 4f // 4dp
    }

    fun getAccentColor(): Color {
        val colorInt = prefs.getInt(KEY_ACCENT_COLOR, DEFAULT_ACCENT_COLOR.toInt())
        return Color(colorInt)
    }

    fun setAccentColor(color: Color) {
        prefs.edit()
            .putInt(KEY_ACCENT_COLOR, color.toArgb())
            .apply()
    }

    fun getTileGap(): Float {
        return prefs.getFloat(KEY_TILE_GAP, DEFAULT_TILE_GAP)
    }

    fun setTileGap(gap: Float) {
        prefs.edit()
            .putFloat(KEY_TILE_GAP, gap)
            .apply()
    }
}
