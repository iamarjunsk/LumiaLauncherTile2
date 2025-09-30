package com.example.lumialaunchertile.data

import androidx.compose.ui.graphics.Color
import com.example.lumialaunchertile.model.Tile
import com.example.lumialaunchertile.model.TileSize

object SampleTiles {
    fun getSampleTiles(): List<Tile> {
        return listOf(
            // Row 0
            Tile(
                id = "phone",
                label = "Phone",
                packageName = "com.android.dialer",
                size = TileSize.SMALL,
                backgroundColor = Color(0xFF0078D7),
                gridX = 0,
                gridY = 0
            ),
            Tile(
                id = "people",
                label = "People",
                packageName = "com.android.contacts",
                size = TileSize.SMALL,
                backgroundColor = Color(0xFF00A3A3),
                gridX = 1,
                gridY = 0
            ),
            Tile(
                id = "messaging",
                label = "Messaging",
                packageName = "com.android.messaging",
                size = TileSize.MEDIUM,
                backgroundColor = Color(0xFF0078D7),
                gridX = 2,
                gridY = 0
            ),
            Tile(
                id = "outlook",
                label = "Outlook",
                packageName = "com.microsoft.outlook",
                size = TileSize.MEDIUM,
                backgroundColor = Color(0xFF0072C6),
                gridX = 4,
                gridY = 0
            ),

            // Row 1
            Tile(
                id = "office",
                label = "Office",
                packageName = "com.microsoft.office",
                size = TileSize.SMALL,
                backgroundColor = Color(0xFFD83B01),
                gridX = 0,
                gridY = 1
            ),
            Tile(
                id = "onedrive",
                label = "OneDrive",
                packageName = "com.microsoft.onedrive",
                size = TileSize.SMALL,
                backgroundColor = Color(0xFF094AB2),
                gridX = 1,
                gridY = 1
            ),

            // Row 2
            Tile(
                id = "whatsapp",
                label = "WhatsApp",
                packageName = "com.whatsapp",
                size = TileSize.MEDIUM,
                backgroundColor = Color(0xFF25D366),
                gridX = 0,
                gridY = 2
            ),
            Tile(
                id = "mail",
                label = "Mail",
                packageName = "com.android.mail",
                size = TileSize.SMALL,
                backgroundColor = Color(0xFF008272),
                gridX = 2,
                gridY = 2
            ),
            Tile(
                id = "store",
                label = "Store",
                packageName = "com.android.store",
                size = TileSize.SMALL,
                backgroundColor = Color(0xFFFF8C00),
                gridX = 3,
                gridY = 2
            ),
            Tile(
                id = "calendar",
                label = "Calendar",
                packageName = "com.android.calendar",
                size = TileSize.MEDIUM,
                backgroundColor = Color(0xFF0078D7),
                gridX = 4,
                gridY = 2
            ),

            // Row 3
            Tile(
                id = "photos",
                label = "Photos",
                packageName = "com.google.photos",
                size = TileSize.SMALL,
                backgroundColor = Color(0xFF7B1FA2),
                gridX = 2,
                gridY = 3
            ),
            Tile(
                id = "maps",
                label = "Maps",
                packageName = "com.google.maps",
                size = TileSize.SMALL,
                backgroundColor = Color(0xFF34A853),
                gridX = 3,
                gridY = 3
            ),

            // Row 4
            Tile(
                id = "ebay",
                label = "eBay",
                packageName = "com.ebay",
                size = TileSize.WIDE,
                backgroundColor = Color(0xFFE53238),
                gridX = 0,
                gridY = 4
            ),
            Tile(
                id = "paypal",
                label = "PayPal",
                packageName = "com.paypal",
                size = TileSize.SMALL,
                backgroundColor = Color(0xFF003087),
                gridX = 4,
                gridY = 4
            ),
            Tile(
                id = "amazon",
                label = "Amazon",
                packageName = "com.amazon",
                size = TileSize.SMALL,
                backgroundColor = Color(0xFFFF9900),
                gridX = 5,
                gridY = 4
            ),

            // Row 5
            Tile(
                id = "camera",
                label = "Camera",
                packageName = "com.android.camera",
                size = TileSize.MEDIUM,
                backgroundColor = Color(0xFF5E5E5E),
                gridX = 0,
                gridY = 5
            ),

            // Row 6
            Tile(
                id = "games",
                label = "Games",
                packageName = "com.android.games",
                size = TileSize.SMALL,
                backgroundColor = Color(0xFF107C10),
                gridX = 2,
                gridY = 5
            ),
            Tile(
                id = "music",
                label = "Music",
                packageName = "com.android.music",
                size = TileSize.SMALL,
                backgroundColor = Color(0xFFE74856),
                gridX = 3,
                gridY = 5
            ),
            Tile(
                id = "skype",
                label = "Skype",
                packageName = "com.skype",
                size = TileSize.SMALL,
                backgroundColor = Color(0xFF00AFF0),
                gridX = 4,
                gridY = 5
            ),
            Tile(
                id = "youtube",
                label = "YouTube",
                packageName = "com.google.youtube",
                size = TileSize.SMALL,
                backgroundColor = Color(0xFFFF0000),
                gridX = 5,
                gridY = 5
            ),

            // Row 6
            Tile(
                id = "weather",
                label = "Weather",
                packageName = "com.android.weather",
                size = TileSize.WIDE,
                backgroundColor = Color(0xFF0063B1),
                gridX = 2,
                gridY = 6
            )
        )
    }
}