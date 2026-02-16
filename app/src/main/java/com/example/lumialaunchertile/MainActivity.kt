package com.example.lumialaunchertile

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.core.content.ContextCompat
import com.example.lumialaunchertile.manager.AppInfo
import com.example.lumialaunchertile.manager.AppInfoManager
import com.example.lumialaunchertile.manager.SmsManager
import com.example.lumialaunchertile.model.LiveTileContent
import com.example.lumialaunchertile.model.Tile
import com.example.lumialaunchertile.ui.LauncherHomeScreen
import com.example.lumialaunchertile.ui.theme.LumiaLauncherTileTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private lateinit var tilePreferences: com.example.lumialaunchertile.manager.TilePreferences
    private lateinit var settingsManager: com.example.lumialaunchertile.manager.SettingsManager
    private lateinit var smsManager: SmsManager
    private lateinit var calendarManager: com.example.lumialaunchertile.manager.CalendarManager
    private lateinit var newsManager: com.example.lumialaunchertile.manager.NewsManager
    private lateinit var contactsManager: com.example.lumialaunchertile.manager.ContactsManager
    private lateinit var phoneManager: com.example.lumialaunchertile.manager.PhoneManager
    private lateinit var photosManager: com.example.lumialaunchertile.manager.PhotosManager

    private var shouldRefreshTiles = false

    private val requestSmsPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            Log.d("MainActivity", "SMS permission granted")
        } else {
            Log.d("MainActivity", "SMS permission denied")
            Toast.makeText(this, "SMS permission required for live Messages tile", Toast.LENGTH_LONG).show()
        }
    }

    private val requestCalendarPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            Log.d("MainActivity", "Calendar permission granted")
        } else {
            Log.d("MainActivity", "Calendar permission denied")
            Toast.makeText(this, "Calendar permission required for live Calendar tile", Toast.LENGTH_LONG).show()
        }
    }

    private val requestContactsPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            Log.d("MainActivity", "Contacts permission granted")
        } else {
            Log.d("MainActivity", "Contacts permission denied")
            Toast.makeText(this, "Contacts permission required for live Contacts tile", Toast.LENGTH_LONG).show()
        }
    }

    private val requestCallLogPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            Log.d("MainActivity", "Call log permission granted")
        } else {
            Log.d("MainActivity", "Call log permission denied")
            Toast.makeText(this, "Call log permission required for live Phone tile", Toast.LENGTH_LONG).show()
        }
    }

    private val requestMediaPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            Log.d("MainActivity", "Media permission granted")
        } else {
            Log.d("MainActivity", "Media permission denied")
            Toast.makeText(this, "Media permission required for live Photos tile", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        tilePreferences = com.example.lumialaunchertile.manager.TilePreferences(this)
        settingsManager = com.example.lumialaunchertile.manager.SettingsManager(this)
        smsManager = SmsManager(this)
        calendarManager = com.example.lumialaunchertile.manager.CalendarManager(this)
        newsManager = com.example.lumialaunchertile.manager.NewsManager(this)
        contactsManager = com.example.lumialaunchertile.manager.ContactsManager(this)
        phoneManager = com.example.lumialaunchertile.manager.PhoneManager(this)
        photosManager = com.example.lumialaunchertile.manager.PhotosManager(this)

        val prefs = getSharedPreferences("permissions", MODE_PRIVATE)

        // Request SMS permission if not granted
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS)
            != PackageManager.PERMISSION_GRANTED && !prefs.getBoolean("sms_asked", false)
        ) {
            prefs.edit().putBoolean("sms_asked", true).apply()
            requestSmsPermissionLauncher.launch(Manifest.permission.READ_SMS)
        }

        // Request Calendar permission if not granted
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR)
            != PackageManager.PERMISSION_GRANTED && !prefs.getBoolean("calendar_asked", false)
        ) {
            prefs.edit().putBoolean("calendar_asked", true).apply()
            requestCalendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
        }

        // Request Contacts permission if not granted
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED && !prefs.getBoolean("contacts_asked", false)
        ) {
            prefs.edit().putBoolean("contacts_asked", true).apply()
            requestContactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }

        // Request Call Log permission if not granted
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALL_LOG)
            != PackageManager.PERMISSION_GRANTED && !prefs.getBoolean("call_log_asked", false)
        ) {
            prefs.edit().putBoolean("call_log_asked", true).apply()
            requestCallLogPermissionLauncher.launch(Manifest.permission.READ_CALL_LOG)
        }

        // Request Media/Photos permission if not granted
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            // Android 14+: Request both full and partial access
            val hasFullAccess = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED
            val hasPartialAccess = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == PackageManager.PERMISSION_GRANTED

            if (!hasFullAccess && !hasPartialAccess && !prefs.getBoolean("media_asked", false)) {
                prefs.edit().putBoolean("media_asked", true).apply()
                requestMediaPermissionLauncher.launch(Manifest.permission.READ_MEDIA_IMAGES)
            }
        } else if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            // Android 13: Request READ_MEDIA_IMAGES (handles both full and limited access)
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES)
                != PackageManager.PERMISSION_GRANTED && !prefs.getBoolean("media_asked", false)
            ) {
                prefs.edit().putBoolean("media_asked", true).apply()
                requestMediaPermissionLauncher.launch(Manifest.permission.READ_MEDIA_IMAGES)
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED && !prefs.getBoolean("media_asked", false)
            ) {
                prefs.edit().putBoolean("media_asked", true).apply()
                requestMediaPermissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }

        setContent {
            var tiles by remember { mutableStateOf<List<Tile>?>(null) }
            var installedApps by remember { mutableStateOf<List<AppInfo>?>(null) }
            var showAppDrawer by remember { mutableStateOf(false) }
            var showSettings by remember { mutableStateOf(false) }
            var errorMessage by remember { mutableStateOf<String?>(null) }

            var accentColor by remember { mutableStateOf(settingsManager.getAccentColor()) }
            var tileGap by remember { mutableStateOf(settingsManager.getTileGap()) }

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
                    // Update all live tiles with content immediately
                    tiles = updateAllLiveTiles(loadedTiles ?: emptyList())
                } catch (e: Exception) {
                    Log.e("MainActivity", "Error loading apps", e)
                    errorMessage = e.message
                    installedApps = emptyList()
                    tiles = emptyList()
                }
            }

            // Refresh all live tiles periodically
            LaunchedEffect(Unit) {
                while (tiles == null) {
                    delay(100) // Wait for tiles to load
                }
                while (true) {
                    // Check if we need to refresh immediately (e.g., after onResume)
                    if (shouldRefreshTiles) {
                        shouldRefreshTiles = false
                        tiles = tiles?.let { updateAllLiveTiles(it) }
                    }
                    delay(10000) // Refresh every 10 seconds
                    tiles = tiles?.let { updateAllLiveTiles(it) }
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
                        Box(modifier = Modifier.fillMaxSize()) {
                            LauncherHomeScreen(
                                tiles = tiles!!,
                                installedApps = installedApps!!,
                                showAppDrawer = showAppDrawer,
                                onTileClick = { tile ->
                                    launchApp(tile)
                                },
                                onTilesChanged = { updatedTiles ->
                                    // No need to update live content here - will happen in periodic refresh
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
                                    val existingTiles = tiles!!

                                    // Check if tile already exists
                                    if (existingTiles.any { it.packageName == app.packageName }) {
                                        Toast.makeText(this@MainActivity, "${app.label} is already on home screen", Toast.LENGTH_SHORT).show()
                                    } else {
                                        // Find empty position and add tile
                                        val appInfoManager = AppInfoManager(this@MainActivity)

                                        // Find next available position
                                        val newPosition = findNextAvailablePosition(existingTiles)
                                        val newTile = appInfoManager.createTileFromApp(
                                            app,
                                            newPosition.first,
                                            newPosition.second
                                        )

                                        tiles = existingTiles + newTile
                                        tilePreferences.saveTiles(tiles!!)
                                        Toast.makeText(this@MainActivity, "Added ${app.label} to home", Toast.LENGTH_SHORT).show()
                                    }
                                    showAppDrawer = false
                                },
                                onOpenSettings = {
                                    showSettings = true
                                    showAppDrawer = false
                                },
                                onUninstallApp = { app ->
                                    uninstallApp(app.packageName)
                                },
                                tileGap = tileGap,
                                modifier = Modifier.fillMaxSize()
                            )

                            // Settings screen overlay
                            if (showSettings) {
                                com.example.lumialaunchertile.ui.SettingsScreen(
                                    currentAccentColor = accentColor,
                                    currentTileGap = tileGap,
                                    onAccentColorChanged = { color ->
                                        accentColor = color
                                        settingsManager.setAccentColor(color)
                                    },
                                    onTileGapChanged = { gap ->
                                        tileGap = gap
                                        settingsManager.setTileGap(gap)
                                    },
                                    onClose = { showSettings = false }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        Log.d("MainActivity", "onResume - triggering tile refresh")
        shouldRefreshTiles = true
    }

    private fun launchApp(tile: Tile) {
        launchAppByPackage(tile.packageName, tile.label)
    }

    private fun launchAppByPackage(packageName: String, appLabel: String) {
        try {
            // Handle custom News tile (live tile only, not a real app)
            if (packageName == "com.example.lumialaunchertile.news") {
                Toast.makeText(this, "News live tile - Check headlines here", Toast.LENGTH_SHORT).show()
                return
            }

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

    private fun uninstallApp(packageName: String) {
        try {
            Toast.makeText(this, "Opening app info for uninstall", Toast.LENGTH_LONG).show()
            Log.d("MainActivity", "Opening app info to uninstall: $packageName")

            // Open app info settings where user can uninstall
            val intent = android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            intent.data = android.net.Uri.parse("package:$packageName")
            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)

            Log.d("MainActivity", "Intent created: action=${intent.action}, data=${intent.data}")

            startActivity(intent)
            Log.d("MainActivity", "App info screen launched successfully")
        } catch (e: Exception) {
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            Log.e("MainActivity", "Error opening app info: $packageName", e)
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

    private suspend fun updateAllLiveTiles(tiles: List<Tile>): List<Tile> {
        return tiles.map { tile ->
            // Update all live tiles
            when {
                isMessagingApp(tile.packageName) && tile.size != com.example.lumialaunchertile.model.TileSize.SMALL -> {
                    val liveContent = smsManager.getUnreadMessagesInfo()
                    tile.copy(liveContent = liveContent)
                }
                isCalendarApp(tile.packageName) && tile.size != com.example.lumialaunchertile.model.TileSize.SMALL -> {
                    val liveContent = calendarManager.getUpcomingEvents()
                    tile.copy(liveContent = liveContent)
                }
                isNewsApp(tile.packageName) && tile.size != com.example.lumialaunchertile.model.TileSize.SMALL -> {
                    val liveContent = newsManager.getNewsHeadlines()
                    tile.copy(liveContent = liveContent)
                }
                isContactsApp(tile.packageName) && tile.size != com.example.lumialaunchertile.model.TileSize.SMALL -> {
                    val liveContent = contactsManager.getRecentContacts()
                    tile.copy(liveContent = liveContent)
                }
                isPhoneApp(tile.packageName) && tile.size != com.example.lumialaunchertile.model.TileSize.SMALL -> {
                    Log.d("MainActivity", "Updating Phone tile: ${tile.packageName}, size: ${tile.size}")
                    val liveContent = phoneManager.getRecentCalls()
                    Log.d("MainActivity", "Phone live content: count=${liveContent.count}, text=${liveContent.text}")
                    tile.copy(liveContent = liveContent)
                }
                isPhotosApp(tile.packageName) && tile.size != com.example.lumialaunchertile.model.TileSize.SMALL -> {
                    val liveContent = photosManager.getRecentPhotos()
                    tile.copy(liveContent = liveContent)
                }
                else -> tile
            }
        }
    }

    private fun isMessagingApp(packageName: String): Boolean {
        // Common messaging app package names
        val messagingPackages = listOf(
            "com.google.android.apps.messaging",  // Google Messages
            "com.android.mms",                     // Stock Android Messaging
            "com.samsung.android.messaging",       // Samsung Messages
            "com.android.messaging"                // AOSP Messaging
        )
        return messagingPackages.contains(packageName)
    }

    private fun isCalendarApp(packageName: String): Boolean {
        // Common calendar app package names
        val calendarPackages = listOf(
            "com.google.android.calendar",         // Google Calendar
            "com.android.calendar",                 // Stock Android Calendar
            "com.samsung.android.calendar",         // Samsung Calendar
            "com.microsoft.office.outlook"          // Outlook (has calendar)
        )
        return calendarPackages.contains(packageName)
    }

    private fun isNewsApp(packageName: String): Boolean {
        // Common news app package names and custom news tile
        val newsPackages = listOf(
            "com.google.android.apps.magazines",    // Google News
            "com.microsoft.amp.apps.bingnews",      // Microsoft News
            "flipboard.app",                        // Flipboard
            "com.linkedin.android.news",            // LinkedIn News
            "com.example.lumialaunchertile.news"    // Custom news tile
        )
        return newsPackages.contains(packageName)
    }

    private fun isContactsApp(packageName: String): Boolean {
        // Common contacts app package names
        val contactsPackages = listOf(
            "com.google.android.contacts",          // Google Contacts
            "com.android.contacts",                 // Stock Contacts
            "com.samsung.android.app.contacts"      // Samsung Contacts
        )
        return contactsPackages.contains(packageName)
    }

    private fun isPhoneApp(packageName: String): Boolean {
        // Common phone/dialer app package names
        val phonePackages = listOf(
            "com.google.android.dialer",            // Google Phone
            "com.android.dialer",                   // Stock Dialer
            "com.android.phone",                    // Stock Phone
            "com.samsung.android.dialer",           // Samsung Phone
            "com.samsung.android.contacts",         // Samsung Contacts (has dialer)
            "com.android.contacts",                 // Stock Contacts (has dialer)
            "com.coloros.dialer",                   // OnePlus/ColorOS Dialer
            "com.oneplus.dialer",                   // OnePlus Dialer
            "com.miui.phone",                       // MIUI Phone
            "com.android.incallui"                  // In-Call UI
        )
        val isPhone = phonePackages.any { packageName.contains(it) }
        if (isPhone) {
            Log.d("MainActivity", "Phone app detected: $packageName")
        }
        return isPhone
    }

    private fun isPhotosApp(packageName: String): Boolean {
        // Common gallery/photos app package names
        val photosPackages = listOf(
            "com.google.android.apps.photos",       // Google Photos
            "com.android.gallery3d",                 // Stock Gallery
            "com.sec.android.gallery3d",             // Samsung Gallery
            "com.miui.gallery",                      // MIUI Gallery
            "com.oneplus.gallery"                    // OnePlus Gallery
        )
        return photosPackages.contains(packageName)
    }
}