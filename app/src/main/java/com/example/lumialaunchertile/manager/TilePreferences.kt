package com.example.lumialaunchertile.manager

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.lumialaunchertile.model.Tile
import com.example.lumialaunchertile.model.TileSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.json.JSONArray
import org.json.JSONObject

class TilePreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("lumia_launcher_tiles", Context.MODE_PRIVATE)

    private companion object {
        const val KEY_TILES = "saved_tiles"
    }

    fun saveTiles(tiles: List<Tile>) {
        try {
            val jsonArray = JSONArray()

            tiles.forEach { tile ->
                val jsonObject = JSONObject().apply {
                    put("id", tile.id)
                    put("label", tile.label)
                    put("packageName", tile.packageName)
                    put("size", tile.size.name)
                    put("backgroundColor", tile.backgroundColor.toArgb())
                    put("gridX", tile.gridX)
                    put("gridY", tile.gridY)
                    // Note: icon is not saved, will be reloaded from app
                }
                jsonArray.put(jsonObject)
            }

            prefs.edit()
                .putString(KEY_TILES, jsonArray.toString())
                .apply()

            Log.d("TilePreferences", "Saved ${tiles.size} tiles")
        } catch (e: Exception) {
            Log.e("TilePreferences", "Error saving tiles", e)
        }
    }

    fun loadTiles(appInfoManager: AppInfoManager): List<Tile>? {
        try {
            val jsonString = prefs.getString(KEY_TILES, null) ?: return null
            val jsonArray = JSONArray(jsonString)

            // Get all installed apps for icon lookup
            val installedApps = appInfoManager.getInstalledApps()
            val appMap = installedApps.associateBy { it.packageName }

            val tiles = mutableListOf<Tile>()
            val seenPackages = mutableSetOf<String>()

            for (i in 0 until jsonArray.length()) {
                val jsonObject = jsonArray.getJSONObject(i)
                val packageName = jsonObject.getString("packageName")

                // Skip duplicate packages (keep only first occurrence)
                if (seenPackages.contains(packageName)) {
                    Log.d("TilePreferences", "Skipping duplicate tile for $packageName")
                    continue
                }
                seenPackages.add(packageName)

                // Get icon from installed apps
                val appInfo = appMap[packageName]

                val tile = Tile(
                    id = jsonObject.getString("id"),
                    label = jsonObject.getString("label"),
                    packageName = packageName,
                    size = TileSize.valueOf(jsonObject.getString("size")),
                    backgroundColor = Color(jsonObject.getInt("backgroundColor")),
                    icon = appInfo?.iconBitmap,
                    gridX = jsonObject.getInt("gridX"),
                    gridY = jsonObject.getInt("gridY")
                )

                tiles.add(tile)
            }

            Log.d("TilePreferences", "Loaded ${tiles.size} tiles (after deduplication)")
            return tiles
        } catch (e: Exception) {
            Log.e("TilePreferences", "Error loading tiles", e)
            return null
        }
    }

    fun hasSavedTiles(): Boolean {
        return prefs.contains(KEY_TILES)
    }

    fun clearTiles() {
        prefs.edit().remove(KEY_TILES).apply()
        Log.d("TilePreferences", "Cleared saved tiles")
    }
}