package com.example.lumialaunchertile.ui

import com.example.lumialaunchertile.model.Tile
import com.example.lumialaunchertile.model.TileSize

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

    private fun getOccupiedCells(tile: Tile): Set<Pair<Int, Int>> {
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
}