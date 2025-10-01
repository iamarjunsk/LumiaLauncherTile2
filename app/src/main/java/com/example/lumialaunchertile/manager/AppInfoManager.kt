package com.example.lumialaunchertile.manager

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.lumialaunchertile.model.Tile
import com.example.lumialaunchertile.model.TileSize
import kotlin.random.Random

data class AppInfo(
    val packageName: String,
    val label: String,
    val iconBitmap: ImageBitmap?
)

class AppInfoManager(private val context: Context) {

    fun getInstalledApps(): List<AppInfo> {
        return try {
            Log.d("AppInfoManager", "Starting getInstalledApps")
            val packageManager = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN, null)
            intent.addCategory(Intent.CATEGORY_LAUNCHER)

            Log.d("AppInfoManager", "Querying installed activities")
            val resolveInfos = packageManager.queryIntentActivities(intent, 0)
            Log.d("AppInfoManager", "Found ${resolveInfos.size} activities")

            // Use map to deduplicate by package name (take first activity per package)
            val uniqueApps = mutableMapOf<String, AppInfo>()

            resolveInfos.forEach { resolveInfo ->
                try {
                    val packageName = resolveInfo.activityInfo.packageName

                    // Skip if we already have this package
                    if (uniqueApps.containsKey(packageName)) {
                        return@forEach
                    }

                    val label = resolveInfo.loadLabel(packageManager).toString()

                    val icon = try {
                        resolveInfo.loadIcon(packageManager)
                    } catch (e: Exception) {
                        Log.w("AppInfoManager", "Failed to load icon for $packageName: ${e.message}")
                        null
                    }

                    val iconBitmap = drawableToImageBitmap(icon)

                    uniqueApps[packageName] = AppInfo(
                        packageName = packageName,
                        label = label,
                        iconBitmap = iconBitmap
                    )
                } catch (e: Exception) {
                    Log.e("AppInfoManager", "Failed to process app", e)
                }
            }

            // Add custom News app entry
            uniqueApps["com.example.lumialaunchertile.news"] = AppInfo(
                packageName = "com.example.lumialaunchertile.news",
                label = "News",
                iconBitmap = null  // Will use default tile rendering
            )

            val apps = uniqueApps.values.toList().sortedBy { it.label.lowercase() }
            Log.d("AppInfoManager", "Successfully loaded ${apps.size} unique apps from ${resolveInfos.size} activities")
            apps
        } catch (e: Exception) {
            Log.e("AppInfoManager", "Critical error in getInstalledApps", e)
            emptyList()
        }
    }

    private fun drawableToImageBitmap(drawable: Drawable?): ImageBitmap? {
        if (drawable == null) return null

        return try {
            // Limit icon size to save memory (max 96x96 for better performance)
            val maxSize = 96
            val bitmap = if (drawable is BitmapDrawable && drawable.bitmap != null) {
                val originalBitmap = drawable.bitmap
                // Always scale to consistent size for memory efficiency
                if (originalBitmap.width != maxSize || originalBitmap.height != maxSize) {
                    val scaled = Bitmap.createScaledBitmap(originalBitmap, maxSize, maxSize, true)
                    // Recycle original if it's different to free memory
                    if (originalBitmap != scaled && !originalBitmap.isRecycled) {
                        originalBitmap.recycle()
                    }
                    scaled
                } else {
                    originalBitmap
                }
            } else {
                val width = minOf(
                    if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else maxSize,
                    maxSize
                )
                val height = minOf(
                    if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else maxSize,
                    maxSize
                )
                // Use ARGB_8888 to support transparency (icons with transparent backgrounds)
                val bitmap = Bitmap.createBitmap(maxSize, maxSize, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                // Clear canvas to transparent
                canvas.drawARGB(0, 0, 0, 0)
                drawable.setBounds(0, 0, maxSize, maxSize)
                drawable.draw(canvas)
                bitmap
            }
            val result = bitmap?.asImageBitmap()
            Log.d("AppInfoManager", "Converted icon to ${bitmap?.width}x${bitmap?.height}")
            result
        } catch (e: Exception) {
            Log.e("AppInfoManager", "Error converting icon to bitmap", e)
            null
        }
    }

    fun createInitialTiles(apps: List<AppInfo>): List<Tile> {
        Log.d("AppInfoManager", "Creating initial tiles for system apps")

        // System apps to show on home screen initially
        val systemAppPackages = listOf(
            "com.android.dialer",           // Phone
            "com.google.android.dialer",    // Google Phone
            "com.android.contacts",         // Contacts
            "com.google.android.contacts",  // Google Contacts
            "com.android.mms",              // SMS
            "com.google.android.apps.messaging", // Messages
            "com.android.chrome",           // Chrome
            "com.android.camera2",          // Camera
            "com.google.android.apps.photos", // Photos
            "com.android.settings",         // Settings
            "com.google.android.gm",        // Gmail
            "com.android.vending"           // Play Store
        )

        val systemApps = apps.filter { app ->
            systemAppPackages.any { pkg -> app.packageName.contains(pkg) }
        }

        Log.d("AppInfoManager", "Found ${systemApps.size} system apps to display")

        val tiles = mutableListOf<Tile>()
        var currentX = 0
        var currentY = 0
        val columns = 6

        val colors = listOf(
            Color(0xFF0078D7), // Blue
            Color(0xFF00A3A3), // Teal
            Color(0xFFE74856), // Red
            Color(0xFF107C10), // Green
            Color(0xFFFF8C00), // Orange
            Color(0xFF5E5E5E), // Gray
            Color(0xFF7B1FA2), // Purple
            Color(0xFF0072C6), // Light Blue
            Color(0xFFD83B01), // Orange Red
            Color(0xFF094AB2), // Dark Blue
        )

        systemApps.forEachIndexed { index, app ->
            // Vary tile sizes for visual interest
            val size = when {
                index == 0 -> TileSize.MEDIUM  // First app (usually Phone)
                index % 5 == 0 -> TileSize.WIDE
                index % 3 == 0 -> TileSize.MEDIUM
                else -> TileSize.SMALL
            }

            // Find next available position
            while (!canPlaceTile(currentX, currentY, size, tiles, columns)) {
                currentX++
                if (currentX >= columns) {
                    currentX = 0
                    currentY++
                }
            }

            tiles.add(
                Tile(
                    id = app.packageName,
                    label = app.label,
                    packageName = app.packageName,
                    size = size,
                    backgroundColor = colors[Random.nextInt(colors.size)],
                    icon = app.iconBitmap,
                    gridX = currentX,
                    gridY = currentY
                )
            )

            currentX += size.columnSpan
            if (currentX >= columns) {
                currentX = 0
                currentY++
            }
        }

        Log.d("AppInfoManager", "Created ${tiles.size} initial tiles")
        return tiles
    }

    fun createTileFromApp(app: AppInfo, gridX: Int, gridY: Int, size: TileSize = TileSize.SMALL): Tile {
        val colors = listOf(
            Color(0xFF0078D7), Color(0xFF00A3A3), Color(0xFFE74856), Color(0xFF107C10),
            Color(0xFFFF8C00), Color(0xFF5E5E5E), Color(0xFF7B1FA2), Color(0xFF0072C6),
            Color(0xFFD83B01), Color(0xFF094AB2)
        )

        return Tile(
            id = app.packageName,
            label = app.label,
            packageName = app.packageName,
            size = size,
            backgroundColor = colors[Random.nextInt(colors.size)],
            icon = app.iconBitmap,
            gridX = gridX,
            gridY = gridY
        )
    }

    private fun canPlaceTile(
        x: Int,
        y: Int,
        size: TileSize,
        existingTiles: List<Tile>,
        columns: Int
    ): Boolean {
        // Check if tile fits within grid bounds
        if (x < 0 || x + size.columnSpan > columns) {
            return false
        }

        // Check for overlaps
        val occupiedCells = mutableSetOf<Pair<Int, Int>>()
        existingTiles.forEach { tile ->
            for (tx in tile.gridX until tile.gridX + tile.size.columnSpan) {
                for (ty in tile.gridY until tile.gridY + tile.size.rowSpan) {
                    occupiedCells.add(Pair(tx, ty))
                }
            }
        }

        for (tx in x until x + size.columnSpan) {
            for (ty in y until y + size.rowSpan) {
                if (Pair(tx, ty) in occupiedCells) {
                    return false
                }
            }
        }

        return true
    }
}