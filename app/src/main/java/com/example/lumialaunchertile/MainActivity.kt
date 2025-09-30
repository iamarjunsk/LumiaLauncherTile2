package com.example.lumialaunchertile

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.lumialaunchertile.manager.AppInfoManager
import com.example.lumialaunchertile.model.Tile
import com.example.lumialaunchertile.ui.LauncherHomeScreen
import com.example.lumialaunchertile.ui.theme.LumiaLauncherTileTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appInfoManager = AppInfoManager(this)
        val installedApps = appInfoManager.getInstalledApps()
        val initialTiles = appInfoManager.convertToTiles(installedApps)

        setContent {
            var tiles by remember { mutableStateOf(initialTiles) }

            LumiaLauncherTileTheme {
                LauncherHomeScreen(
                    tiles = tiles,
                    onTileClick = { tile ->
                        launchApp(tile)
                    },
                    onTilesChanged = { updatedTiles ->
                        tiles = updatedTiles
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    private fun launchApp(tile: Tile) {
        try {
            val intent = packageManager.getLaunchIntentForPackage(tile.packageName)
            if (intent != null) {
                startActivity(intent)
            } else {
                Toast.makeText(this, "${tile.label} not installed", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Cannot open ${tile.label}", Toast.LENGTH_SHORT).show()
        }
    }
}