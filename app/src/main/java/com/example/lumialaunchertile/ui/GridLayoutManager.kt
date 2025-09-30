package com.example.lumialaunchertile.ui

import com.example.lumialaunchertile.model.Tile
import com.example.lumialaunchertile.model.TileSize
import kotlin.math.abs

class GridLayoutManager(private val columns: Int = 6) {

    data class GridPosition(val x: Int, val y: Int)

    fun calculateTilePositions(tiles: List<Tile>): Map<String, GridPosition> {
        val positions = mutableMapOf<String, GridPosition>()

        tiles.forEach { tile ->
            positions[tile.id] = GridPosition(tile.gridX, tile.gridY)
        }

        return positions
    }

    fun isPositionValid(tile: Tile, existingTiles: List<Tile>): Boolean {
        // Check if tile fits within grid bounds
        if (tile.gridX < 0 || tile.gridX + tile.size.columnSpan > columns) {
            return false
        }

        if (tile.gridY < 0) {
            return false
        }

        // Check for overlaps with existing tiles
        val tileOccupiedCells = getOccupiedCells(tile)

        existingTiles.forEach { existingTile ->
            if (existingTile.id != tile.id) {
                val existingOccupiedCells = getOccupiedCells(existingTile)
                if (tileOccupiedCells.any { it in existingOccupiedCells }) {
                    return false
                }
            }
        }

        return true
    }

    fun getOccupiedCells(tile: Tile): Set<Pair<Int, Int>> {
        val cells = mutableSetOf<Pair<Int, Int>>()
        for (x in tile.gridX until tile.gridX + tile.size.columnSpan) {
            for (y in tile.gridY until tile.gridY + tile.size.rowSpan) {
                cells.add(Pair(x, y))
            }
        }
        return cells
    }

    fun findNextAvailablePosition(size: TileSize, existingTiles: List<Tile>): GridPosition? {
        var row = 0
        val maxAttempts = 100

        repeat(maxAttempts) {
            for (col in 0..columns - size.columnSpan) {
                val testTile = Tile(
                    id = "test",
                    label = "",
                    packageName = "",
                    size = size,
                    backgroundColor = androidx.compose.ui.graphics.Color.White,
                    gridX = col,
                    gridY = row
                )

                if (isPositionValid(testTile, existingTiles)) {
                    return GridPosition(col, row)
                }
            }
            row++
        }

        return null
    }

    /**
     * Finds the nearest valid position for a tile, prioritizing positions close to the target
     */
    fun findNearestValidPosition(
        targetX: Int,
        targetY: Int,
        size: TileSize,
        existingTiles: List<Tile>,
        excludeTileId: String? = null
    ): GridPosition? {
        // Filter out the tile being moved
        val otherTiles = excludeTileId?.let { id ->
            existingTiles.filter { it.id != id }
        } ?: existingTiles

        // First, check if target position is valid
        val testTile = Tile(
            id = excludeTileId ?: "test",
            label = "",
            packageName = "",
            size = size,
            backgroundColor = androidx.compose.ui.graphics.Color.White,
            gridX = targetX.coerceIn(0, columns - size.columnSpan),
            gridY = targetY.coerceAtLeast(0)
        )

        if (isPositionValid(testTile, otherTiles)) {
            return GridPosition(testTile.gridX, testTile.gridY)
        }

        // Search in expanding spiral pattern for nearest valid position
        val candidates = mutableListOf<Pair<GridPosition, Int>>()
        val maxSearchRadius = 20

        for (radius in 1..maxSearchRadius) {
            for (dy in -radius..radius) {
                for (dx in -radius..radius) {
                    if (abs(dx) != radius && abs(dy) != radius) continue // Only check perimeter

                    val testX = (targetX + dx).coerceIn(0, columns - size.columnSpan)
                    val testY = (targetY + dy).coerceAtLeast(0)

                    val candidate = Tile(
                        id = excludeTileId ?: "test",
                        label = "",
                        packageName = "",
                        size = size,
                        backgroundColor = androidx.compose.ui.graphics.Color.White,
                        gridX = testX,
                        gridY = testY
                    )

                    if (isPositionValid(candidate, otherTiles)) {
                        val distance = abs(testX - targetX) + abs(testY - targetY)
                        candidates.add(Pair(GridPosition(testX, testY), distance))
                    }
                }
            }

            // Return the closest valid position found in this radius
            if (candidates.isNotEmpty()) {
                return candidates.minByOrNull { it.second }?.first
            }
        }

        // Fallback: scan from top-left
        return findNextAvailablePosition(size, otherTiles)
    }

    /**
     * Compacts the grid by moving tiles upward to fill gaps
     */
    fun compactGrid(tiles: List<Tile>): List<Tile> {
        if (tiles.isEmpty()) return tiles

        // Sort tiles by current Y position (top to bottom)
        val sortedTiles = tiles.sortedBy { it.gridY }
        val compactedTiles = mutableListOf<Tile>()

        sortedTiles.forEach { tile ->
            var bestY = 0
            var foundPosition = false

            // Try to place as high as possible
            while (bestY <= tile.gridY) {
                val testTile = tile.copy(gridY = bestY)
                if (isPositionValid(testTile, compactedTiles)) {
                    compactedTiles.add(testTile)
                    foundPosition = true
                    break
                }
                bestY++
            }

            if (!foundPosition) {
                // Keep original position if no better position found
                compactedTiles.add(tile)
            }
        }

        return compactedTiles
    }

    /**
     * Checks if resizing a tile at its current position is valid
     */
    fun canResize(tile: Tile, newSize: TileSize, existingTiles: List<Tile>): Boolean {
        // Check if new size fits within grid
        if (tile.gridX + newSize.columnSpan > columns) {
            return false
        }

        // Create test tile with new size
        val resizedTile = tile.copy(size = newSize)

        // Check if resized tile overlaps with any other tile
        return isPositionValid(resizedTile, existingTiles)
    }

    /**
     * Attempts to resize a tile, moving it if necessary to accommodate the new size
     */
    fun resizeTile(tile: Tile, newSize: TileSize, existingTiles: List<Tile>): Tile? {
        // First try at current position
        if (canResize(tile, newSize, existingTiles)) {
            return tile.copy(size = newSize)
        }

        // Try to find a nearby position where the resized tile fits
        val otherTiles = existingTiles.filter { it.id != tile.id }
        val newPosition = findNearestValidPosition(
            tile.gridX,
            tile.gridY,
            newSize,
            otherTiles,
            tile.id
        )

        return newPosition?.let {
            tile.copy(size = newSize, gridX = it.x, gridY = it.y)
        }
    }
}