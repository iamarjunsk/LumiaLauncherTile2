package com.example.lumialaunchertile.manager

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.lumialaunchertile.model.Tile
import com.example.lumialaunchertile.model.TileSize
import kotlin.random.Random

data class AppInfo(
    val packageName: String,
    val label: String,
    val icon: Drawable?
)

class AppInfoManager(private val context: Context) {

    fun getInstalledApps(): List<AppInfo> {
        val packageManager = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null)
        intent.addCategory(Intent.CATEGORY_LAUNCHER)

        val apps = packageManager.queryIntentActivities(intent, 0)
            .map { resolveInfo ->
                AppInfo(
                    packageName = resolveInfo.activityInfo.packageName,
                    label = resolveInfo.loadLabel(packageManager).toString(),
                    icon = resolveInfo.loadIcon(packageManager)
                )
            }
            .sortedBy { it.label.lowercase() }

        return apps
    }

    private fun drawableToImageBitmap(drawable: Drawable?): ImageBitmap? {
        if (drawable == null) return null

        val bitmap = if (drawable is BitmapDrawable) {
            drawable.bitmap
        } else {
            val width = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else 96
            val height = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else 96
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bitmap
        }

        return bitmap.asImageBitmap()
    }

    fun convertToTiles(apps: List<AppInfo>): List<Tile> {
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

        apps.forEachIndexed { index, app ->
            // Vary tile sizes for visual interest
            val size = when {
                index % 7 == 0 -> TileSize.WIDE
                index % 5 == 0 -> TileSize.MEDIUM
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
                    icon = drawableToImageBitmap(app.icon),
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

        return tiles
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