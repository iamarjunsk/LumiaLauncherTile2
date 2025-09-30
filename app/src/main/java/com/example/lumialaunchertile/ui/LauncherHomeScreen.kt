package com.example.lumialaunchertile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.lumialaunchertile.model.Tile
import com.example.lumialaunchertile.model.TileSize
import kotlin.math.roundToInt

@Composable
fun LauncherHomeScreen(
    tiles: List<Tile>,
    onTileClick: (Tile) -> Unit,
    onTilesChanged: (List<Tile>) -> Unit,
    modifier: Modifier = Modifier
) {
    var resizingTileId by remember { mutableStateOf<String?>(null) }
    var currentTiles by remember { mutableStateOf(tiles) }
    var draggingTileId by remember { mutableStateOf<String?>(null) }
    var dragEnabledTileId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var dragStartGridPosition by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenWidth = configuration.screenWidthDp.dp
    val gridPadding = 8.dp
    val tileSpacing = 4.dp
    val columns = 6

    // Calculate tile size based on screen width
    val tileSize = (screenWidth - (gridPadding * 2) - (tileSpacing * (columns - 1))) / columns
    val cellSizePx = with(density) { (tileSize + tileSpacing).toPx() }

    // Calculate total height needed for all tiles
    val maxBottomPosition = currentTiles.maxOfOrNull { tile ->
        tile.gridY + tile.size.rowSpan
    } ?: 0
    val totalHeight = (tileSize + tileSpacing) * maxBottomPosition + gridPadding

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .verticalScroll(rememberScrollState())
    ) {
        Box(
            modifier = Modifier
                .size(width = screenWidth, height = totalHeight)
                .padding(gridPadding)
        ) {
            currentTiles.forEach { tile ->
                val isDragging = draggingTileId == tile.id
                val baseXOffset = (tileSize + tileSpacing) * tile.gridX
                val baseYOffset = (tileSize + tileSpacing) * tile.gridY

                Box(
                    modifier = Modifier
                        .offset {
                            if (isDragging) {
                                val baseXPx = baseXOffset.roundToPx()
                                val baseYPx = baseYOffset.roundToPx()
                                IntOffset(
                                    (baseXPx + dragOffset.x).roundToInt(),
                                    (baseYPx + dragOffset.y).roundToInt()
                                )
                            } else {
                                IntOffset(baseXOffset.roundToPx(), baseYOffset.roundToPx())
                            }
                        }
                        .zIndex(if (isDragging) 1f else 0f)
                ) {
                    TileItem(
                        tile = tile,
                        tileSize = tileSize,
                        onClick = {
                            if (resizingTileId == null && draggingTileId == null && dragEnabledTileId == null) {
                                onTileClick(tile)
                            }
                        },
                        onLongPress = {
                            if (draggingTileId == null && dragEnabledTileId == null) {
                                // Long press enables drag mode for this tile
                                dragEnabledTileId = tile.id
                                resizingTileId = null
                            }
                        },
                        onResize = {
                            val newSize = getNextTileSize(tile.size)
                            val updatedTiles = currentTiles.map { t ->
                                if (t.id == tile.id) {
                                    t.copy(size = newSize)
                                } else t
                            }
                            currentTiles = updatedTiles
                            onTilesChanged(updatedTiles)
                        },
                        onDragStart = {
                            // Only allow drag if this tile is drag-enabled
                            if (dragEnabledTileId == tile.id) {
                                draggingTileId = tile.id
                                resizingTileId = null
                                dragOffset = Offset.Zero
                                dragStartGridPosition = Pair(tile.gridX, tile.gridY)
                            }
                        },
                        onDrag = { delta ->
                            // Only allow drag if currently dragging this tile
                            if (draggingTileId == tile.id) {
                                dragOffset += delta
                            }
                        },
                        onDragEnd = {
                            if (draggingTileId != null && draggingTileId == tile.id) {
                                // Calculate new grid position based on total drag distance
                                val gridDeltaX = (dragOffset.x / cellSizePx).roundToInt()
                                val gridDeltaY = (dragOffset.y / cellSizePx).roundToInt()

                                val startPos = dragStartGridPosition ?: Pair(tile.gridX, tile.gridY)
                                val newGridX = (startPos.first + gridDeltaX)
                                    .coerceIn(0, columns - tile.size.columnSpan)
                                val newGridY = (startPos.second + gridDeltaY)
                                    .coerceAtLeast(0)

                                // Create updated tiles list with dropped tile at new position
                                val droppedTile = tile.copy(gridX = newGridX, gridY = newGridY)
                                val otherTiles = currentTiles.filter { it.id != tile.id }

                                // Put dropped tile first so it keeps its position
                                val reorderedTiles = listOf(droppedTile) + otherTiles

                                // Resolve any overlaps (other tiles will move around the dropped tile)
                                val resolvedTiles = resolveOverlaps(reorderedTiles, columns)
                                currentTiles = resolvedTiles
                                onTilesChanged(resolvedTiles)

                                draggingTileId = null
                                dragEnabledTileId = null
                                dragOffset = Offset.Zero
                                dragStartGridPosition = null
                            }
                        },
                        isResizeMode = resizingTileId == tile.id,
                        isDragging = isDragging,
                        isDragEnabled = dragEnabledTileId == tile.id
                    )
                }
            }
        }
    }
}

private fun getNextTileSize(currentSize: TileSize): TileSize {
    return when (currentSize) {
        TileSize.SMALL -> TileSize.MEDIUM
        TileSize.MEDIUM -> TileSize.WIDE
        TileSize.WIDE -> TileSize.SMALL
    }
}

private fun resolveOverlaps(tiles: List<Tile>, columns: Int): List<Tile> {
    val mutableTiles = tiles.toMutableList()

    fun getOccupiedCells(tile: Tile): Set<Pair<Int, Int>> {
        val cells = mutableSetOf<Pair<Int, Int>>()
        for (x in tile.gridX until tile.gridX + tile.size.columnSpan) {
            for (y in tile.gridY until tile.gridY + tile.size.rowSpan) {
                cells.add(Pair(x, y))
            }
        }
        return cells
    }

    fun tilesOverlap(tile1: Tile, tile2: Tile): Boolean {
        if (tile1.id == tile2.id) return false
        val cells1 = getOccupiedCells(tile1)
        val cells2 = getOccupiedCells(tile2)
        return cells1.any { it in cells2 }
    }

    fun canPlaceTile(tile: Tile, otherTiles: List<Tile>): Boolean {
        // Check if within bounds
        if (tile.gridX < 0 || tile.gridX + tile.size.columnSpan > columns || tile.gridY < 0) {
            return false
        }
        // Check if overlaps with any other tile
        return otherTiles.none { tilesOverlap(tile, it) }
    }

    fun findAvailablePosition(tile: Tile, otherTiles: List<Tile>, preferredDirection: String = "right"): Pair<Int, Int>? {
        // Try multiple strategies to find a position
        val strategies = when (preferredDirection) {
            "right" -> listOf(
                { x: Int, y: Int -> Pair(x + 1, y) },  // Move right
                { x: Int, y: Int -> Pair(x, y + 1) },  // Move down
                { x: Int, y: Int -> Pair(x - 1, y) },  // Move left
            )
            "left" -> listOf(
                { x: Int, y: Int -> Pair(x - 1, y) },  // Move left
                { x: Int, y: Int -> Pair(x, y + 1) },  // Move down
                { x: Int, y: Int -> Pair(x + 1, y) },  // Move right
            )
            else -> listOf(
                { x: Int, y: Int -> Pair(x, y + 1) },  // Move down
                { x: Int, y: Int -> Pair(x + 1, y) },  // Move right
                { x: Int, y: Int -> Pair(x - 1, y) },  // Move left
            )
        }

        // Try each direction
        for (strategy in strategies) {
            var testX = tile.gridX
            var testY = tile.gridY

            for (attempt in 0..20) {
                val (newX, newY) = strategy(testX, testY)
                testX = newX
                testY = newY

                val testTile = tile.copy(gridX = testX, gridY = testY)
                if (canPlaceTile(testTile, otherTiles)) {
                    return Pair(testX, testY)
                }
            }
        }

        // If nothing works, try scanning the entire grid from the current row downwards
        var row = tile.gridY
        for (attempt in 0..50) {
            for (col in 0..(columns - tile.size.columnSpan)) {
                val testTile = tile.copy(gridX = col, gridY = row)
                if (canPlaceTile(testTile, otherTiles)) {
                    return Pair(col, row)
                }
            }
            row++
        }

        return null
    }

    // The first tile is the dropped tile - it should stay in place
    // All other tiles should move around it
    if (mutableTiles.isEmpty()) return emptyList()

    val droppedTile = mutableTiles[0]
    val restTiles = mutableTiles.drop(1).toMutableList()

    // Find all tiles that overlap with the dropped tile and need to move
    val tilesToMove = mutableSetOf<String>()
    restTiles.forEach { tile ->
        if (tilesOverlap(droppedTile, tile)) {
            tilesToMove.add(tile.id)
        }
    }

    // Iteratively resolve overlaps
    var hasChanges = true
    var iterations = 0
    val maxIterations = 50

    while (hasChanges && iterations < maxIterations) {
        hasChanges = false
        iterations++

        for (i in restTiles.indices) {
            val currentTile = restTiles[i]

            // Check overlap with dropped tile
            if (tilesOverlap(currentTile, droppedTile)) {
                hasChanges = true
                tilesToMove.add(currentTile.id)

                // Determine direction to push based on relative position to dropped tile
                val direction = when {
                    currentTile.gridX > droppedTile.gridX -> "right"
                    currentTile.gridX < droppedTile.gridX -> "left"
                    currentTile.gridY >= droppedTile.gridY -> "down"
                    else -> "down"
                }

                val otherTiles = listOf(droppedTile) + restTiles.filterIndexed { index, _ -> index != i }
                val newPosition = findAvailablePosition(currentTile, otherTiles, direction)

                if (newPosition != null) {
                    restTiles[i] = currentTile.copy(
                        gridX = newPosition.first,
                        gridY = newPosition.second
                    )
                }
            }

            // Check overlaps with other tiles
            val otherRestTiles = restTiles.filterIndexed { index, _ -> index != i }
            val overlappingWithOthers = otherRestTiles.filter { tilesOverlap(currentTile, it) }

            if (overlappingWithOthers.isNotEmpty()) {
                hasChanges = true

                overlappingWithOthers.forEach { overlappingTile ->
                    val tileIndex = restTiles.indexOfFirst { it.id == overlappingTile.id }
                    if (tileIndex != -1 && tileIndex != i) {
                        val direction = when {
                            overlappingTile.gridX > currentTile.gridX -> "right"
                            overlappingTile.gridX < currentTile.gridX -> "left"
                            else -> "down"
                        }

                        val allOtherTiles = listOf(droppedTile) + restTiles.filter { it.id != overlappingTile.id }
                        val newPosition = findAvailablePosition(overlappingTile, allOtherTiles, direction)

                        if (newPosition != null) {
                            restTiles[tileIndex] = overlappingTile.copy(
                                gridX = newPosition.first,
                                gridY = newPosition.second
                            )
                        }
                    }
                }
            }
        }
    }

    return listOf(droppedTile) + restTiles
}