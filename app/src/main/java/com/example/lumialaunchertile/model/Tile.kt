package com.example.lumialaunchertile.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap

enum class TileSize(val columnSpan: Int, val rowSpan: Int) {
    SMALL(1, 1),    // 1x1
    MEDIUM(2, 2),   // 2x2
    WIDE(4, 2)      // 4x2
}

data class LiveTileContent(
    val count: Int = 0,
    val text: String = "",
    val messages: List<String> = emptyList(),  // Multiple messages to cycle through
    val temperature: String = "",  // For weather tile
    val weatherCondition: String = "",  // For weather tile
    val location: String = "",  // For weather tile
    val contactPhotoUris: List<String> = emptyList(),  // For contacts tile photos
    val photoUris: List<String> = emptyList(),  // For photos tile - gallery photos
    val type: LiveTileType = LiveTileType.MESSAGE
)

enum class LiveTileType {
    MESSAGE,
    WEATHER,
    EMAIL,
    CALENDAR,
    NEWS,
    PLAYSTORE,
    CONTACTS,
    PHONE,
    PHOTOS
}

data class Tile(
    val id: String,
    val label: String,
    val packageName: String,
    val size: TileSize,
    val backgroundColor: Color,
    val icon: ImageBitmap? = null,
    val gridX: Int,  // Column position (0-5 for 6-column grid)
    val gridY: Int,  // Row position
    val liveContent: LiveTileContent? = null  // Optional live tile content
)