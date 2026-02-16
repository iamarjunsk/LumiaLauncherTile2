package com.example.lumialaunchertile.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.runtime.LaunchedEffect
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
    onOpenSettings: () -> Unit = {},
    onUninstallApp: (com.example.lumialaunchertile.manager.AppInfo) -> Unit = {},
    tileGap: Float = 4f,
    modifier: Modifier = Modifier
) {
    var resizingTileId by remember { mutableStateOf<String?>(null) }
    var currentTiles by remember { mutableStateOf(tiles) }
    var originalTilesBeforeDrag by remember { mutableStateOf<List<Tile>>(emptyList()) }
    var draggingTileId by remember { mutableStateOf<String?>(null) }
    var dragEnabledTileId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var dragStartPosition by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var drawerSwipeOffset by remember { mutableStateOf(0f) }

    // Update currentTiles when tiles prop changes, but not while dragging
    LaunchedEffect(tiles) {
        if (draggingTileId == null && dragEnabledTileId == null) {
            currentTiles = tiles
        }
    }

    val gridLayoutManager = remember { GridLayoutManager(columns = 6) }
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenWidth = configuration.screenWidthDp.dp
    val gridPadding = 16.dp
    val tileSpacing = tileGap.dp
    val columns = 6

    // Calculate tile size based on screen width
    val tileSize = (screenWidth - (gridPadding * 2) - (tileSpacing * (columns - 1))) / columns
    val cellSizePx = with(density) { (tileSize + tileSpacing).toPx() }

    // Calculate total height needed for all tiles
    val maxBottomPosition = if (currentTiles.isEmpty()) {
        10 // Minimum height if no tiles
    } else {
        currentTiles.maxOfOrNull { tile ->
            tile.gridY + tile.size.rowSpan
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

                // Calculate base position from tile's grid coordinates
                val baseXOffset = (tileSize + tileSpacing) * tile.gridX
                val baseYOffset = (tileSize + tileSpacing) * tile.gridY

                // Target position for animation
                val targetOffset = with(density) {
                    IntOffset(
                        baseXOffset.roundToPx(),
                        baseYOffset.roundToPx()
                    )
                }

                // Animate position changes with smooth spring animation
                val animatedOffset by animateIntOffsetAsState(
                    targetValue = targetOffset,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "tile_position_${tile.id}"
                )

                Box(
                    modifier = Modifier
                        .offset {
                            if (isDragging) {
                                // Tile follows finger smoothly during drag
                                with(density) {
                                    val baseXPx = baseXOffset.roundToPx()
                                    val baseYPx = baseYOffset.roundToPx()
                                    IntOffset(
                                        (baseXPx + dragOffset.x).roundToInt(),
                                        (baseYPx + dragOffset.y).roundToInt()
                                    )
                                }
                            } else {
                                // Use animated position for smooth repositioning
                                animatedOffset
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

                            // Use GridLayoutManager to attempt resize
                            val resizedTile = gridLayoutManager.resizeTile(tile, newSize, currentTiles)

                            if (resizedTile != null) {
                                // Resize successful
                                val updatedTiles = currentTiles.map { t ->
                                    if (t.id == tile.id) resizedTile else t
                                }

                                // Apply grid compaction to fill gaps
                                val compactedTiles = gridLayoutManager.compactGrid(updatedTiles)

                                currentTiles = compactedTiles
                                onTilesChanged(compactedTiles)
                            }
                            // If resizedTile is null, resize failed - do nothing
                        },
                        onDelete = {
                            // Remove the tile from the list
                            val updatedTiles = currentTiles.filter { it.id != tile.id }

                            // Apply grid compaction to fill gaps
                            val compactedTiles = gridLayoutManager.compactGrid(updatedTiles)

                            currentTiles = compactedTiles
                            onTilesChanged(compactedTiles)

                            // Exit resize/drag mode
                            resizingTileId = null
                            dragEnabledTileId = null
                        },
                        onDragStart = {
                            // Only allow drag if this tile is drag-enabled
                            if (dragEnabledTileId == tile.id) {
                                draggingTileId = tile.id
                                resizingTileId = null
                                dragOffset = Offset.Zero
                                dragStartPosition = Pair(tile.gridX, tile.gridY)
                                originalTilesBeforeDrag = currentTiles
                            }
                        },
                        onDrag = { delta ->
                            // Only allow drag if currently dragging this tile
                            if (draggingTileId == tile.id) {
                                dragOffset += delta

                                // Don't update tile positions during drag - just accumulate offset
                                // Tiles will animate to final positions on dragEnd
                            }
                        },
                        onDragEnd = {
                            if (draggingTileId != null && draggingTileId == tile.id) {
                                // Calculate final target position
                                val gridDeltaX = (dragOffset.x / cellSizePx).roundToInt()
                                val gridDeltaY = (dragOffset.y / cellSizePx).roundToInt()

                                val startPos = dragStartPosition ?: Pair(tile.gridX, tile.gridY)
                                val targetGridX = (startPos.first + gridDeltaX)
                                    .coerceIn(0, columns - tile.size.columnSpan)
                                val targetGridY = (startPos.second + gridDeltaY)
                                    .coerceAtLeast(0)

                                // Remove dragged tile from current tiles first
                                val tilesWithoutDragged = currentTiles.filter { it.id != tile.id }

                                // Push other tiles down at final position
                                val pushedTiles = gridLayoutManager.pushTilesDown(
                                    tile,
                                    targetGridX,
                                    targetGridY,
                                    tilesWithoutDragged
                                )

                                // Add dragged tile at new position
                                val movedTile = tile.copy(
                                    gridX = targetGridX,
                                    gridY = targetGridY
                                )
                                val updatedTiles = pushedTiles + movedTile

                                // Apply grid compaction to fill any gaps
                                val compactedTiles = gridLayoutManager.compactGrid(updatedTiles)

                                currentTiles = compactedTiles
                                onTilesChanged(compactedTiles)

                                draggingTileId = null
                                resizingTileId = tile.id
                                dragOffset = Offset.Zero
                                dragStartPosition = null
                                originalTilesBeforeDrag = emptyList()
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
                },
                onOpenSettings = onOpenSettings,
                onUninstallApp = onUninstallApp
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