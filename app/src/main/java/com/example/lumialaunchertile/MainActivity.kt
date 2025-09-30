package com.example.lumialaunchertile

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.lumialaunchertile.manager.AppInfo
import com.example.lumialaunchertile.manager.AppInfoManager
import com.example.lumialaunchertile.model.Tile
import com.example.lumialaunchertile.ui.LauncherHomeScreen
import com.example.lumialaunchertile.ui.theme.LumiaLauncherTileTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private lateinit var tilePreferences: com.example.lumialaunchertile.manager.TilePreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        tilePreferences = com.example.lumialaunchertile.manager.TilePreferences(this)

        setContent {
            var tiles by remember { mutableStateOf<List<Tile>?>(null) }
            var installedApps by remember { mutableStateOf<List<AppInfo>?>(null) }
            var showAppDrawer by remember { mutableStateOf(false) }
            var errorMessage by remember { mutableStateOf<String?>(null) }

            // Load apps and tiles asynchronously
            LaunchedEffect(Unit) {
                try {
                    Log.d("MainActivity", "Starting to load apps...")
                    val appInfoManager = AppInfoManager(this@MainActivity)

                    val apps = withContext(Dispatchers.IO) {
                        Log.d("MainActivity", "Loading installed apps...")
                        appInfoManager.getInstalledApps()
                    }
                    Log.d("MainActivity", "Loaded ${apps.size} apps")

                    val loadedTiles = withContext(Dispatchers.Default) {
                        // Try to load saved tiles first
                        if (tilePreferences.hasSavedTiles()) {
                            Log.d("MainActivity", "Loading saved tiles...")
                            tilePreferences.loadTiles(appInfoManager)
                        } else {
                            Log.d("MainActivity", "Creating initial tiles (system apps only)...")
                            appInfoManager.createInitialTiles(apps)
                        }
                    }
                    Log.d("MainActivity", "Created ${loadedTiles?.size ?: 0} tiles")

                    installedApps = apps
                    tiles = loadedTiles ?: emptyList()
                } catch (e: Exception) {
                    Log.e("MainActivity", "Error loading apps", e)
                    errorMessage = e.message
                    installedApps = emptyList()
                    tiles = emptyList()
                }
            }

            LumiaLauncherTileTheme {
                when {
                    errorMessage != null -> {
                        Box(
                            modifier = Modifier.fillMaxSize().background(Color.Black),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Error: $errorMessage", color = Color.White)
                        }
                    }
                    tiles == null || installedApps == null -> {
                        Box(
                            modifier = Modifier.fillMaxSize().background(Color.Black),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = Color.White)
                        }
                    }
                    else -> {
                        LauncherHomeScreen(
                            tiles = tiles!!,
                            installedApps = installedApps!!,
                            showAppDrawer = showAppDrawer,
                            onTileClick = { tile ->
                                launchApp(tile)
                            },
                            onTilesChanged = { updatedTiles ->
                                tiles = updatedTiles
                                tilePreferences.saveTiles(updatedTiles)
                            },
                            onOpenAppDrawer = { showAppDrawer = true },
                            onCloseAppDrawer = { showAppDrawer = false },
                            onAppClick = { app ->
                                launchAppByPackage(app.packageName, app.label)
                                showAppDrawer = false
                            },
                            onAddTile = { app ->
                                Log.d("MainActivity", "Adding tile for ${app.label}")
                                // Find empty position and add tile
                                val appInfoManager = AppInfoManager(this@MainActivity)
                                val existingTiles = tiles!!

                                // Find next available position
                                val newPosition = findNextAvailablePosition(existingTiles)
                                val newTile = appInfoManager.createTileFromApp(
                                    app,
                                    newPosition.first,
                                    newPosition.second
                                )

                                tiles = existingTiles + newTile
                                tilePreferences.saveTiles(tiles!!)
                                showAppDrawer = false
                                Toast.makeText(this@MainActivity, "Added ${app.label} to home", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }

    private fun launchApp(tile: Tile) {
        launchAppByPackage(tile.packageName, tile.label)
    }

    private fun launchAppByPackage(packageName: String, appLabel: String) {
        try {
            val intent = packageManager.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                startActivity(intent)
            } else {
                Toast.makeText(this, "$appLabel not installed", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Cannot open $appLabel", Toast.LENGTH_SHORT).show()
        }
    }

    private fun findNextAvailablePosition(existingTiles: List<Tile>): Pair<Int, Int> {
        val columns = 6
        val occupiedCells = mutableSetOf<Pair<Int, Int>>()

        // Mark all occupied cells
        existingTiles.forEach { tile ->
            for (x in tile.gridX until tile.gridX + tile.size.columnSpan) {
                for (y in tile.gridY until tile.gridY + tile.size.rowSpan) {
                    occupiedCells.add(Pair(x, y))
                }
            }
        }

        // Find first available position (1x1)
        var y = 0
        while (true) {
            for (x in 0 until columns) {
                if (!occupiedCells.contains(Pair(x, y))) {
                    return Pair(x, y)
                }
            }
            y++
        }
    }
}