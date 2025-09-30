package com.example.lumialaunchertile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.pointer.pointerInput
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
    installedApps: List<com.example.lumialaunchertile.manager.AppInfo>,
    showAppDrawer: Boolean,
    onTileClick: (Tile) -> Unit,
    onTilesChanged: (List<Tile>) -> Unit,
    onOpenAppDrawer: () -> Unit,
    onCloseAppDrawer: () -> Unit,
    onAppClick: (com.example.lumialaunchertile.manager.AppInfo) -> Unit,
    onAddTile: (com.example.lumialaunchertile.manager.AppInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    var resizingTileId by remember { mutableStateOf<String?>(null) }
    var currentTiles by remember(tiles) { mutableStateOf(tiles) }
    var originalTiles by remember(tiles) { mutableStateOf(tiles) }
    var draggingTileId by remember { mutableStateOf<String?>(null) }
    var dragEnabledTileId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var dragStartGridPosition by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var pushedDownTiles by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var drawerSwipeOffset by remember { mutableStateOf(0f) }

    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenWidth = configuration.screenWidthDp.dp
    val gridPadding = 16.dp
    val tileSpacing = 4.dp
    val columns = 6

    // Calculate tile size based on screen width
    val tileSize = (screenWidth - (gridPadding * 2) - (tileSpacing * (columns - 1))) / columns
    val cellSizePx = with(density) { (tileSize + tileSpacing).toPx() }

    // Calculate total height needed for all tiles (including pushed down ones)
    val maxBottomPosition = if (currentTiles.isEmpty()) {
        10 // Minimum height if no tiles
    } else {
        currentTiles.maxOfOrNull { tile ->
            val baseBottom = tile.gridY + tile.size.rowSpan
            // Add extra space if this tile is pushed down
            val pushDownRows = pushedDownTiles[tile.id] ?: 0
            baseBottom + pushDownRows
        } ?: 10
    }
    val totalHeight = (tileSize + tileSpacing) * maxBottomPosition + gridPadding + 100.dp

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(draggingTileId, dragEnabledTileId, showAppDrawer) {
                    // Only detect swipe when not in drag/resize mode and drawer is closed
                    if (draggingTileId == null && dragEnabledTileId == null && resizingTileId == null && !showAppDrawer) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                drawerSwipeOffset = 0f
                            },
                            onDragEnd = {
                                val screenWidthPx = size.width.toFloat()
                                // Swipe left detected if offset is negative and > 30% of screen
                                if (drawerSwipeOffset < -screenWidthPx * 0.3f) {
                                    onOpenAppDrawer()
                                }
                                drawerSwipeOffset = 0f
                            },
                            onDragCancel = {
                                drawerSwipeOffset = 0f
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                // Only track left swipes (negative dragAmount)
                                if (dragAmount < 0 || drawerSwipeOffset < 0) {
                                    drawerSwipeOffset = (drawerSwipeOffset + dragAmount).coerceAtMost(0f)
                                    change.consume()
                                }
                            }
                        )
                    }
                }
                .verticalScroll(rememberScrollState())
        ) {
        Box(
            modifier = Modifier
                .size(width = screenWidth, height = totalHeight)
                .padding(
                    start = gridPadding,
                    end = gridPadding,
                    top = 48.dp,  // Significant top padding for status bar and breathing room
                    bottom = gridPadding
                )
        ) {
            currentTiles.forEach { tile ->
                val isDragging = draggingTileId == tile.id
                val pushDownRows = pushedDownTiles[tile.id] ?: 0

                // Calculate base position
                val baseXOffset = (tileSize + tileSpacing) * tile.gridX
                val baseYOffset = (tileSize + tileSpacing) * tile.gridY

                // If pushed down, add offset based on number of rows
                val pushDownOffset = (tileSize + tileSpacing) * pushDownRows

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
                                val pushDownPx = pushDownOffset.roundToPx()
                                IntOffset(
                                    baseXOffset.roundToPx(),
                                    baseYOffset.roundToPx() + pushDownPx
                                )
                            }
                        }
                        .zIndex(if (isDragging) 1f else 0f)
                ) {
                    TileItem(
                        tile = tile,
                        tileSize = tileSize,
                        onClick = {
                            if (resizingTileId != null || dragEnabledTileId != null) {
                                // Exit resize/drag mode when clicking the tile
                                resizingTileId = null
                                dragEnabledTileId = null
                            } else if (draggingTileId == null) {
                                onTileClick(tile)
                            }
                        },
                        onLongPress = {
                            if (draggingTileId == null) {
                                // Long press enables BOTH resize and reposition
                                resizingTileId = tile.id
                                dragEnabledTileId = tile.id
                            }
                        },
                        onResize = {
                            val newSize = getNextTileSize(tile.size)

                            // Check if the new size fits within grid bounds
                            if (tile.gridX + newSize.columnSpan > columns) {
                                // Can't resize - would exceed grid width
                                return@TileItem
                            }

                            // Calculate which tiles need to be pushed down due to resize
                            val pushDownMap = calculateCascadingPushDown(
                                tile.gridX,
                                tile.gridY,
                                newSize,
                                currentTiles,
                                tile.id
                            )

                            // Apply the resize and push down affected tiles
                            val updatedTiles = currentTiles.map { t ->
                                if (t.id == tile.id) {
                                    // Resize this tile
                                    t.copy(size = newSize)
                                } else {
                                    // Push down other tiles if needed
                                    val pushDownRows = pushDownMap[t.id] ?: 0
                                    if (pushDownRows > 0) {
                                        t.copy(gridY = t.gridY + pushDownRows)
                                    } else {
                                        t
                                    }
                                }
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
                                originalTiles = currentTiles
                                pushedDownTiles = emptyMap()
                            }
                        },
                        onDrag = { delta ->
                            // Only allow drag if currently dragging this tile
                            if (draggingTileId == tile.id) {
                                dragOffset += delta

                                // Calculate current grid position of dragged tile
                                val gridDeltaX = (dragOffset.x / cellSizePx).roundToInt()
                                val gridDeltaY = (dragOffset.y / cellSizePx).roundToInt()
                                val startPos = dragStartGridPosition ?: Pair(tile.gridX, tile.gridY)
                                val currentGridX = (startPos.first + gridDeltaX)
                                    .coerceIn(0, columns - tile.size.columnSpan)
                                val currentGridY = (startPos.second + gridDeltaY)
                                    .coerceAtLeast(0)

                                // Calculate cascading push-down for all tiles
                                pushedDownTiles = calculateCascadingPushDown(
                                    currentGridX,
                                    currentGridY,
                                    tile.size,
                                    originalTiles,
                                    tile.id
                                )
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

                                // Validate: check if position is within bounds and tile fits
                                val isValidPosition = newGridX >= 0 &&
                                        newGridX + tile.size.columnSpan <= columns &&
                                        newGridY >= 0

                                if (isValidPosition) {
                                    // Create the dropped tile with new position
                                    val droppedTile = tile.copy(gridX = newGridX, gridY = newGridY)

                                    // Apply cascading push-down offsets to all affected tiles
                                    val updatedTiles = originalTiles.map { t ->
                                        if (t.id == tile.id) {
                                            droppedTile
                                        } else {
                                            val pushDownRows = pushedDownTiles[t.id] ?: 0
                                            if (pushDownRows > 0) {
                                                t.copy(gridY = t.gridY + pushDownRows)
                                            } else {
                                                t
                                            }
                                        }
                                    }

                                    currentTiles = updatedTiles
                                    onTilesChanged(updatedTiles)
                                } else {
                                    // Invalid drop - restore original positions
                                    currentTiles = originalTiles
                                }

                                draggingTileId = null
                                // Keep drag and resize enabled after drag ends
                                // dragEnabledTileId stays as tile.id
                                resizingTileId = tile.id
                                dragOffset = Offset.Zero
                                dragStartGridPosition = null
                                pushedDownTiles = emptyMap()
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

        // App Drawer - follows swipe
        val screenWidthPx = with(density) { screenWidth.toPx() }
        val drawerOffsetPx = if (showAppDrawer) {
            0f
        } else {
            // Start off-screen right, move left as user swipes
            screenWidthPx + drawerSwipeOffset
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(drawerOffsetPx.toInt(), 0) }
        ) {
            AppDrawer(
                apps = installedApps,
                onAppClick = onAppClick,
                onAddTile = onAddTile,
                onClose = {
                    drawerSwipeOffset = 0f
                    onCloseAppDrawer()
                }
            )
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

private fun calculateCascadingPushDown(
    draggedTileGridX: Int,
    draggedTileGridY: Int,
    draggedTileSize: TileSize,
    originalTiles: List<Tile>,
    draggedTileId: String
): Map<String, Int> {
    // Map of tile ID to push-down offset (in rows)
    val pushDownOffsets = mutableMapOf<String, Int>()

    fun tilesOverlap(
        x1: Int, y1: Int, width1: Int, height1: Int,
        x2: Int, y2: Int, width2: Int, height2: Int
    ): Boolean {
        val xOverlap = x1 < x2 + width2 && x1 + width1 > x2
        val yOverlap = y1 < y2 + height2 && y1 + height1 > y2
        return xOverlap && yOverlap
    }

    // Find directly overlapping tiles
    val directlyOverlapping = originalTiles.filter { tile ->
        if (tile.id == draggedTileId) return@filter false

        tilesOverlap(
            draggedTileGridX, draggedTileGridY, draggedTileSize.columnSpan, draggedTileSize.rowSpan,
            tile.gridX, tile.gridY, tile.size.columnSpan, tile.size.rowSpan
        )
    }

    // Initialize: directly overlapping tiles get pushed by dragged tile's row span
    directlyOverlapping.forEach { tile ->
        pushDownOffsets[tile.id] = draggedTileSize.rowSpan
    }

    // Cascade: check if pushed tiles now overlap with tiles below
    var hasChanges = true
    var iterations = 0
    val maxIterations = 50

    while (hasChanges && iterations < maxIterations) {
        hasChanges = false
        iterations++

        originalTiles.forEach { tile ->
            if (tile.id == draggedTileId) return@forEach

            val currentPushDown = pushDownOffsets[tile.id] ?: 0
            val newY = tile.gridY + currentPushDown

            // Check if this tile (at its new position) overlaps with any other tile
            originalTiles.forEach { otherTile ->
                if (otherTile.id == tile.id || otherTile.id == draggedTileId) return@forEach

                val otherPushDown = pushDownOffsets[otherTile.id] ?: 0
                val otherNewY = otherTile.gridY + otherPushDown

                // Check if they overlap
                if (tilesOverlap(
                        tile.gridX, newY, tile.size.columnSpan, tile.size.rowSpan,
                        otherTile.gridX, otherNewY, otherTile.size.columnSpan, otherTile.size.rowSpan
                    )) {
                    // Calculate how much we need to push the other tile
                    val neededPushDown = (newY + tile.size.rowSpan) - otherTile.gridY
                    if (neededPushDown > otherPushDown) {
                        pushDownOffsets[otherTile.id] = neededPushDown
                        hasChanges = true
                    }
                }
            }
        }
    }

    return pushDownOffsets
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