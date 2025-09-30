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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.example.lumialaunchertile.model.Tile
import com.example.lumialaunchertile.model.TileSize

@Composable
fun LauncherHomeScreen(
    tiles: List<Tile>,
    onTileClick: (Tile) -> Unit,
    onTilesChanged: (List<Tile>) -> Unit,
    modifier: Modifier = Modifier
) {
    var resizingTileId by remember { mutableStateOf<String?>(null) }
    var currentTiles by remember { mutableStateOf(tiles) }

    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    val gridPadding = 8.dp
    val tileSpacing = 4.dp
    val columns = 6

    // Calculate tile size based on screen width
    val tileSize = (screenWidth - (gridPadding * 2) - (tileSpacing * (columns - 1))) / columns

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
                val xOffset = (tileSize + tileSpacing) * tile.gridX
                val yOffset = (tileSize + tileSpacing) * tile.gridY

                Box(
                    modifier = Modifier
                        .offset(x = xOffset, y = yOffset)
                ) {
                    TileItem(
                        tile = tile,
                        tileSize = tileSize,
                        onClick = { onTileClick(tile) },
                        onLongPress = {
                            resizingTileId = if (resizingTileId == tile.id) null else tile.id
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
                        isResizeMode = resizingTileId == tile.id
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