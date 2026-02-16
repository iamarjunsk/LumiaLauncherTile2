package com.example.lumialaunchertile.ui

import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lumialaunchertile.manager.AppInfo
import kotlinx.coroutines.launch

// Sealed class for list items (header or app)
private sealed class DrawerItem {
    data class Header(val letter: String) : DrawerItem()
    data class App(val appInfo: AppInfo) : DrawerItem()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDrawer(
    apps: List<AppInfo>,
    onAppClick: (AppInfo) -> Unit,
    onAddTile: (AppInfo) -> Unit,
    onClose: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onUninstallApp: (AppInfo) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var showAlphabetGrid by remember { mutableStateOf(false) }
    var selectedApp by remember { mutableStateOf<AppInfo?>(null) }
    var uninstallingApp by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    // Flatten apps into a single list with headers
    val drawerItems = remember(apps, searchQuery) {
        try {
            Log.d("AppDrawer", "Creating drawer items for ${apps.size} apps, search: '$searchQuery'")

            val filteredApps = if (searchQuery.isBlank()) {
                apps
            } else {
                apps.filter { it.label.contains(searchQuery, ignoreCase = true) }
            }

            val grouped = filteredApps
                .sortedBy { it.label.lowercase() }
                .groupBy { it.label.firstOrNull()?.uppercaseChar() ?: '#' }

            val items = mutableListOf<DrawerItem>()
            grouped.entries.sortedBy { it.key }.forEach { (letter, appList) ->
                items.add(DrawerItem.Header(letter.toString()))
                appList.forEach { app ->
                    items.add(DrawerItem.App(app))
                }
            }

            Log.d("AppDrawer", "Created ${items.size} drawer items (${grouped.size} groups)")
            items
        } catch (e: Exception) {
            Log.e("AppDrawer", "Error creating drawer items", e)
            emptyList()
        }
    }

    // Calculate indices for alphabet navigation
    val alphabetIndices = remember(drawerItems) {
        val indices = mutableMapOf<String, Int>()
        drawerItems.forEachIndexed { index, item ->
            if (item is DrawerItem.Header) {
                indices[item.letter] = index
            }
        }
        indices
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            // Top bar
            AppDrawerTopBar(
                onClose = onClose,
                onOpenSettings = onOpenSettings
            )

            // Search bar
            AppDrawerSearchBar(
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it }
            )

            // App list
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                items(
                    items = drawerItems,
                    key = { item ->
                        when (item) {
                            is DrawerItem.Header -> "header_${item.letter}"
                            is DrawerItem.App -> "app_${item.appInfo.packageName}_${item.appInfo.label.hashCode()}"
                        }
                    }
                ) { item ->
                    when (item) {
                        is DrawerItem.Header -> {
                            AppDrawerHeader(
                                letter = item.letter,
                                onClick = { showAlphabetGrid = true }
                            )
                        }
                        is DrawerItem.App -> {
                            AppDrawerItem(
                                app = item.appInfo,
                                onClick = { onAppClick(item.appInfo) },
                                onLongPress = { selectedApp = item.appInfo },
                                isUninstalling = uninstallingApp == item.appInfo.packageName
                            )
                        }
                    }
                }

                // Bottom spacing
                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(100.dp))
                }
            }
        }

        // Alphabet grid overlay
        if (showAlphabetGrid) {
            AlphabetGridOverlay(
                alphabets = alphabetIndices.keys.toList(),
                onAlphabetClick = { letter ->
                    showAlphabetGrid = false
                    coroutineScope.launch {
                        alphabetIndices[letter]?.let { index ->
                            listState.animateScrollToItem(index)
                        }
                    }
                },
                onDismiss = { showAlphabetGrid = false }
            )
        }

        // App actions dialog
        if (selectedApp != null) {
            val appToAction = selectedApp!!  // Capture the app to avoid null pointer
            AppActionsDialog(
                app = appToAction,
                onPinToHome = {
                    selectedApp = null
                    onAddTile(appToAction)
                },
                onUninstall = {
                    selectedApp = null
                    uninstallingApp = appToAction.packageName
                    onUninstallApp(appToAction)
                    // Reset uninstalling state after a delay
                    coroutineScope.launch {
                        kotlinx.coroutines.delay(2000)
                        uninstallingApp = null
                    }
                },
                onDismiss = { selectedApp = null }
            )
        }
    }
}

@Composable
private fun AppDrawerTopBar(
    onClose: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "apps",
            color = Color.White,
            fontSize = 32.sp,
            fontWeight = FontWeight.Light
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onOpenSettings) {
                Text("⚙", fontSize = 28.sp, color = Color.White)
            }
            TextButton(onClick = onClose) {
                Text("×", fontSize = 32.sp, color = Color.White)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppDrawerSearchBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit
) {
    TextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        placeholder = {
            Text("search", color = Color.Gray)
        },
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color(0xFF1A1A1A),
            unfocusedContainerColor = Color(0xFF1A1A1A),
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            cursorColor = Color.White,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
private fun AppDrawerHeader(
    letter: String,
    onClick: () -> Unit
) {
    Text(
        text = letter,
        color = Color.White,
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp)
    )
}

@Composable
private fun AppDrawerItem(
    app: AppInfo,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    isUninstalling: Boolean = false
) {
    val alpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isUninstalling) 0.3f else 1f,
        animationSpec = androidx.compose.animation.core.tween(300),
        label = "app_item_alpha"
    )

    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isUninstalling) 0.9f else 1f,
        animationSpec = androidx.compose.animation.core.tween(300),
        label = "app_item_scale"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer(
                alpha = alpha,
                scaleX = scale,
                scaleY = scale
            )
            .pointerInput(app.packageName) {
                detectTapGestures(
                    onLongPress = { onLongPress() },
                    onTap = { onClick() }
                )
            }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // App icon
        if (app.iconBitmap != null) {
            Image(
                bitmap = app.iconBitmap,
                contentDescription = app.label,
                modifier = Modifier.size(40.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Color(0xFF1A1A1A), shape = RoundedCornerShape(8.dp))
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        // App name
        Text(
            text = app.label,
            color = Color.White,
            fontSize = 18.sp
        )
    }
}

@Composable
private fun AlphabetGridOverlay(
    alphabets: List<String>,
    onAlphabetClick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.95f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val rows = (alphabets.size + 4) / 5

            for (row in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    for (col in 0 until 5) {
                        val index = row * 5 + col
                        if (index < alphabets.size) {
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        onAlphabetClick(alphabets[index])
                                    }
                                    .background(
                                        Color(0xFF1A1A1A),
                                        shape = RoundedCornerShape(4.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = alphabets[index],
                                    color = Color.White,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.size(60.dp))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun AppActionsDialog(
    app: AppInfo,
    onPinToHome: () -> Unit,
    onUninstall: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1A1A1A),
        title = {
            Text(text = app.label, color = Color.White)
        },
        text = {
            Text(
                text = "Choose an action:",
                color = Color.White.copy(alpha = 0.8f)
            )
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        android.util.Log.e("AppDrawer", "!!!!! PIN TO HOME CLICKED FOR: ${app.packageName} !!!!!")
                        onPinToHome()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0078D7))
                ) {
                    Text("Pin to home")
                }
                Button(
                    onClick = {
                        android.util.Log.e("AppDrawer", "!!!!! UNINSTALL CLICKED FOR: ${app.packageName} !!!!!")
                        onUninstall()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))
                ) {
                    Text("Uninstall")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color.White.copy(alpha = 0.6f))
            }
        }
    )
}