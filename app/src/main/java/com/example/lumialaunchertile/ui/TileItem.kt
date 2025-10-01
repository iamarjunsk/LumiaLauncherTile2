package com.example.lumialaunchertile.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lumialaunchertile.model.LiveTileType
import com.example.lumialaunchertile.model.Tile
import com.example.lumialaunchertile.model.TileSize

@Composable
fun TileItem(
    tile: Tile,
    tileSize: Dp,
    onClick: () -> Unit,
    onLongPress: () -> Unit = {},
    onResize: () -> Unit = {},
    onDelete: () -> Unit = {},
    onDragStart: () -> Unit = {},
    onDrag: (Offset) -> Unit = {},
    onDragEnd: () -> Unit = {},
    isResizeMode: Boolean = false,
    isDragging: Boolean = false,
    isDragEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = when {
            isDragging -> 1.1f
            isPressed && !isResizeMode -> 0.95f
            else -> 1f
        },
        animationSpec = tween(durationMillis = 100),
        label = "tile_press_scale"
    )

    val width = tileSize * tile.size.columnSpan + (4.dp * (tile.size.columnSpan - 1))
    val height = tileSize * tile.size.rowSpan + (4.dp * (tile.size.rowSpan - 1))

    var isInDragMode by remember { mutableStateOf(false) }

    // Live tile animation state - cycles between different views
    var liveContentState by remember { mutableStateOf(0) }
    var messageIndex by remember { mutableStateOf(0) }

    // Auto-cycle live content every 4 seconds (Windows Phone style)
    LaunchedEffect(tile.liveContent) {
        if (tile.liveContent != null && tile.liveContent.count > 0) {
            while (true) {
                delay(4000) // Change view every 4 seconds
                liveContentState = (liveContentState + 1) % 3 // Cycle through 3 views

                // If showing message preview, cycle through messages
                if (liveContentState == 2 && tile.liveContent.messages.isNotEmpty()) {
                    messageIndex = (messageIndex + 1) % tile.liveContent.messages.size
                }
            }
        }
    }

    Box(
        modifier = modifier
            .size(width = width, height = height)
            .scale(scale)
            .shadow(if (isDragging) 8.dp else 0.dp)
            .then(
                if (isDragEnabled && !isDragging) {
                    Modifier.border(3.dp, Color.White.copy(alpha = 0.8f))
                } else {
                    Modifier
                }
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(tile.backgroundColor.copy(alpha = if (isDragging) 0.9f else 1f))
                .then(
                    // Add clickable for tap detection when in resize/drag mode
                    if (isResizeMode || isDragEnabled) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            onClick()
                        }
                    } else {
                        Modifier
                    }
                )
                .pointerInput(tile.id, isResizeMode, isDragEnabled) {
                    if (isDragEnabled) {
                        // Drag-enabled mode: detect drag gestures
                        detectDragGestures(
                            onDragStart = {
                                isInDragMode = true
                                onDragStart()
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                onDrag(dragAmount)
                            },
                            onDragEnd = {
                                isInDragMode = false
                                onDragEnd()
                            },
                            onDragCancel = {
                                isInDragMode = false
                                onDragEnd()
                            }
                        )
                    } else {
                        // Normal mode: detect long press and tap
                        detectTapGestures(
                            onLongPress = {
                                onLongPress()
                            },
                            onTap = {
                                onClick()
                            }
                        )
                    }
                }
                .padding(
                    // Reduce padding for Contacts and Photos live tiles for edge-to-edge effect
                    if (tile.liveContent?.type == LiveTileType.CONTACTS ||
                        tile.liveContent?.type == LiveTileType.PHOTOS) {
                        0.dp
                    } else {
                        12.dp
                    }
                )
        ) {
            when (tile.size) {
                TileSize.SMALL -> {
                    // Small tiles: Icon only, centered
                    tile.icon?.let { icon ->
                        Image(
                            bitmap = icon,
                            contentDescription = tile.label,
                            modifier = Modifier
                                .size(40.dp)
                                .align(Alignment.Center)
                        )
                    }
                }
                TileSize.MEDIUM, TileSize.WIDE -> {
                    // Medium and Wide tiles: Icon at top, label at bottom (Windows Phone style)
                    // Show live content if available
                    if (tile.liveContent != null) {
                        // Determine if we should show live content
                        val showLiveContent = when (tile.liveContent.type) {
                            LiveTileType.MESSAGE -> tile.liveContent.count > 0
                            LiveTileType.WEATHER -> tile.liveContent.temperature.isNotEmpty()
                            LiveTileType.EMAIL -> tile.liveContent.count > 0
                            LiveTileType.CALENDAR -> tile.liveContent.count > 0
                            LiveTileType.NEWS -> tile.liveContent.count > 0
                            LiveTileType.PLAYSTORE -> true  // Always show Play Store info
                            LiveTileType.CONTACTS -> tile.liveContent.count > 0
                            LiveTileType.PHONE -> tile.liveContent.count > 0
                            LiveTileType.PHOTOS -> tile.liveContent.count > 0
                        }

                        if (showLiveContent) {
                            // Contacts tile: No flip animation, render directly without AnimatedContent
                            if (tile.liveContent.type == LiveTileType.CONTACTS) {
                                // Windows Phone People tile - Irregular mosaic with 3D flip animations
                                val photoUris = tile.liveContent.contactPhotoUris

                                if (photoUris.isNotEmpty()) {
                                    // Define irregular grid blocks (Windows Phone style mosaic)
                                    // Each block has: row, col, rowSpan, colSpan
                                    data class TileBlock(val row: Int, val col: Int, val rowSpan: Int, val colSpan: Int, val index: Int)

                                    val blocks = remember {
                                        listOf(
                                            TileBlock(0, 0, 2, 2, 0),  // Large 2x2 block top-left
                                            TileBlock(0, 2, 1, 1, 1),  // Small 1x1 top-right
                                            TileBlock(1, 2, 1, 1, 2),  // Small 1x1 middle-right
                                            TileBlock(2, 0, 1, 1, 3),  // Small 1x1 bottom-left
                                            TileBlock(2, 1, 1, 2, 4),  // Wide 1x2 bottom-middle/right
                                        )
                                    }

                                    // Photo indices for each block with 3D flip state
                                    val blockPhotos = remember { blocks.map { mutableStateOf(it.index % photoUris.size) } }
                                    val blockRotations = remember { blocks.map { mutableStateOf(0f) } }

                                    // Launch independent flip animations for each block
                                    blockPhotos.forEachIndexed { index, photoState ->
                                        val rotation = blockRotations[index]
                                        LaunchedEffect(photoUris) {
                                            // Random initial delay (2-6 seconds)
                                            delay((2000L..6000L).random())

                                            while (true) {
                                                // Perform 3D flip animation
                                                // Rotate to 90 degrees (hide current photo)
                                                val startTime = System.currentTimeMillis()
                                                while (rotation.value < 90f) {
                                                    rotation.value = ((System.currentTimeMillis() - startTime) / 200f * 90f).coerceAtMost(90f)
                                                    delay(16)
                                                }

                                                // Change photo at 90 degrees (invisible)
                                                photoState.value = (photoState.value + 1) % photoUris.size

                                                // Continue rotation to 180 degrees (show new photo)
                                                while (rotation.value < 180f) {
                                                    rotation.value = (90f + (System.currentTimeMillis() - startTime - 200) / 200f * 90f).coerceAtMost(180f)
                                                    delay(16)
                                                }

                                                // Reset rotation
                                                rotation.value = 0f

                                                // Random delay before next flip (6-12 seconds)
                                                delay((6000L..12000L).random())
                                            }
                                        }
                                    }

                                    // Render irregular mosaic grid
                                    androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
                                        // Create 3 rows
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            // Row 0 (height = 2/4)
                                            Row(
                                                modifier = Modifier.weight(2f).fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                // Large block 2x2
                                                val block0Photo = blockPhotos[0].value
                                                val block0Rotation = blockRotations[0].value
                                                androidx.compose.foundation.layout.Box(
                                                    modifier = Modifier.weight(2f).fillMaxSize()
                                                        .graphicsLayer {
                                                            rotationY = block0Rotation
                                                            cameraDistance = 12f * density
                                                        }
                                                ) {
                                                    coil.compose.AsyncImage(
                                                        model = android.net.Uri.parse(photoUris[block0Photo]),
                                                        contentDescription = "Contact",
                                                        modifier = Modifier.fillMaxSize(),
                                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                                    )
                                                }

                                                // Column for two small blocks
                                                Column(
                                                    modifier = Modifier.weight(1f).fillMaxSize(),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    // Small block 1x1 (top-right)
                                                    val block1Photo = blockPhotos[1].value
                                                    val block1Rotation = blockRotations[1].value
                                                    androidx.compose.foundation.layout.Box(
                                                        modifier = Modifier.weight(1f).fillMaxWidth()
                                                            .graphicsLayer {
                                                                rotationY = block1Rotation
                                                                cameraDistance = 12f * density
                                                            }
                                                    ) {
                                                        coil.compose.AsyncImage(
                                                            model = android.net.Uri.parse(photoUris[block1Photo]),
                                                            contentDescription = "Contact",
                                                            modifier = Modifier.fillMaxSize(),
                                                            contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                                        )
                                                    }

                                                    // Small block 1x1 (middle-right)
                                                    val block2Photo = blockPhotos[2].value
                                                    val block2Rotation = blockRotations[2].value
                                                    androidx.compose.foundation.layout.Box(
                                                        modifier = Modifier.weight(1f).fillMaxWidth()
                                                            .graphicsLayer {
                                                                rotationY = block2Rotation
                                                                cameraDistance = 12f * density
                                                            }
                                                    ) {
                                                        coil.compose.AsyncImage(
                                                            model = android.net.Uri.parse(photoUris[block2Photo]),
                                                            contentDescription = "Contact",
                                                            modifier = Modifier.fillMaxSize(),
                                                            contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                                        )
                                                    }
                                                }
                                            }

                                            // Row 2 (height = 1/3)
                                            Row(
                                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                // Small block 1x1 (bottom-left)
                                                val block3Photo = blockPhotos[3].value
                                                val block3Rotation = blockRotations[3].value
                                                androidx.compose.foundation.layout.Box(
                                                    modifier = Modifier.weight(1f).fillMaxSize()
                                                        .graphicsLayer {
                                                            rotationY = block3Rotation
                                                            cameraDistance = 12f * density
                                                        }
                                                ) {
                                                    coil.compose.AsyncImage(
                                                        model = android.net.Uri.parse(photoUris[block3Photo]),
                                                        contentDescription = "Contact",
                                                        modifier = Modifier.fillMaxSize(),
                                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                                    )
                                                }

                                                // Wide block 1x2 (bottom-middle/right)
                                                val block4Photo = blockPhotos[4].value
                                                val block4Rotation = blockRotations[4].value
                                                androidx.compose.foundation.layout.Box(
                                                    modifier = Modifier.weight(2f).fillMaxSize()
                                                        .graphicsLayer {
                                                            rotationY = block4Rotation
                                                            cameraDistance = 12f * density
                                                        }
                                                ) {
                                                    coil.compose.AsyncImage(
                                                        model = android.net.Uri.parse(photoUris[block4Photo]),
                                                        contentDescription = "Contact",
                                                        modifier = Modifier.fillMaxSize(),
                                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    // No favorite contacts with photos
                                    androidx.compose.foundation.layout.Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "No favorite contacts with photos",
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }
                                }
                            } else if (tile.liveContent.type == LiveTileType.PHOTOS) {
                                // Windows Phone Photos tile - Slideshow with pan/zoom animations
                                val photoUris = tile.liveContent.photoUris

                                if (photoUris.isNotEmpty()) {
                                    // Current photo index and animation state
                                    var currentPhotoIndex by remember { mutableStateOf(0) }
                                    var panX by remember { mutableStateOf(0f) }
                                    var panY by remember { mutableStateOf(0f) }
                                    var scale by remember { mutableStateOf(1f) }

                                    // Auto-advance photos with Ken Burns effect (pan + zoom)
                                    LaunchedEffect(photoUris) {
                                        while (true) {
                                            // Random Ken Burns effect parameters (reduced range to stay within bounds)
                                            val startScale = kotlin.random.Random.nextFloat() * 0.15f + 1.0f
                                            val endScale = kotlin.random.Random.nextFloat() * 0.15f + 1.05f
                                            val startPanX = kotlin.random.Random.nextFloat() * 20f - 10f
                                            val endPanX = kotlin.random.Random.nextFloat() * 20f - 10f
                                            val startPanY = kotlin.random.Random.nextFloat() * 20f - 10f
                                            val endPanY = kotlin.random.Random.nextFloat() * 20f - 10f

                                            // Animate for 5 seconds
                                            val duration = 5000L
                                            val startTime = System.currentTimeMillis()

                                            while (System.currentTimeMillis() - startTime < duration) {
                                                val progress = (System.currentTimeMillis() - startTime).toFloat() / duration
                                                scale = startScale + (endScale - startScale) * progress
                                                panX = startPanX + (endPanX - startPanX) * progress
                                                panY = startPanY + (endPanY - startPanY) * progress
                                                delay(16)
                                            }

                                            // Move to next photo
                                            currentPhotoIndex = (currentPhotoIndex + 1) % photoUris.size
                                            // Reset animation
                                            scale = 1f
                                            panX = 0f
                                            panY = 0f
                                            delay(500) // Brief pause between photos
                                        }
                                    }

                                    // Render current photo with Ken Burns effect
                                    androidx.compose.foundation.layout.Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clipToBounds(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        coil.compose.AsyncImage(
                                            model = photoUris[currentPhotoIndex],
                                            contentDescription = "Photo",
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer {
                                                    scaleX = scale
                                                    scaleY = scale
                                                    translationX = panX
                                                    translationY = panY
                                                    clip = true
                                                },
                                            contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                        )
                                    }
                                } else {
                                    // No photos found
                                    androidx.compose.foundation.layout.Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "No photos found",
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }
                                }
                            } else {
                                // All other tile types: use AnimatedContent with flip animation
                                AnimatedContent(
                                    targetState = liveContentState,
                                    transitionSpec = {
                                        slideInVertically(
                                            initialOffsetY = { it },
                                            animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing)
                                        ) togetherWith slideOutVertically(
                                            targetOffsetY = { -it },
                                            animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing)
                                        )
                                    },
                                    label = "live_tile_content"
                                ) { state ->
                                    when (tile.liveContent.type) {
                                        LiveTileType.WEATHER -> {
                                            when (state) {
                                                0 -> {
                                                    // View 1: Icon + Large temperature
                                                    Column(
                                                        modifier = Modifier.fillMaxSize(),
                                                        verticalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        tile.icon?.let { icon ->
                                                            Image(
                                                                bitmap = icon,
                                                                contentDescription = tile.label,
                                                                modifier = Modifier.size(40.dp)
                                                            )
                                                        }

                                                        Column {
                                                            Text(
                                                                text = tile.liveContent.temperature,
                                                                color = Color.White,
                                                                fontSize = 56.sp,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                            Text(
                                                                text = tile.liveContent.weatherCondition,
                                                                color = Color.White.copy(alpha = 0.9f),
                                                                fontSize = 16.sp,
                                                                fontWeight = FontWeight.SemiBold
                                                            )
                                                        }
                                                    }
                                                }
                                                1 -> {
                                            // View 2: Location + Condition
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    tile.icon?.let { icon ->
                                                        Image(
                                                            bitmap = icon,
                                                            contentDescription = tile.label,
                                                            modifier = Modifier.size(36.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = tile.liveContent.temperature,
                                                        color = Color.White,
                                                        fontSize = 28.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }

                                                Column {
                                                    Text(
                                                        text = tile.liveContent.location,
                                                        color = Color.White,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(
                                                        text = tile.liveContent.text,
                                                        color = Color.White.copy(alpha = 0.9f),
                                                        fontSize = 12.sp,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                        else -> {
                                            // View 3: Full details
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = tile.liveContent.temperature,
                                                    color = Color.White,
                                                    fontSize = 48.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = tile.liveContent.location,
                                                    color = Color.White,
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                Text(
                                                    text = tile.liveContent.weatherCondition,
                                                    color = Color.White.copy(alpha = 0.85f),
                                                    fontSize = 14.sp
                                                )
                                            }
                                        }
                                    }
                                }
                                LiveTileType.EMAIL -> {
                                    // Email tile views (similar to Messages)
                                    when (state) {
                                        0 -> {
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                tile.icon?.let { icon ->
                                                    Image(
                                                        bitmap = icon,
                                                        contentDescription = tile.label,
                                                        modifier = Modifier.size(40.dp)
                                                    )
                                                }

                                                Column {
                                                    Text(
                                                        text = "${tile.liveContent.count}",
                                                        color = Color.White,
                                                        fontSize = 48.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = if (tile.liveContent.count == 1) "unread email" else "unread emails",
                                                        color = Color.White.copy(alpha = 0.9f),
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                        }
                                        1 -> {
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    tile.icon?.let { icon ->
                                                        Image(
                                                            bitmap = icon,
                                                            contentDescription = tile.label,
                                                            modifier = Modifier.size(36.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = "${tile.liveContent.count}",
                                                        color = Color.White,
                                                        fontSize = 24.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }

                                                Text(
                                                    text = tile.liveContent.text,
                                                    color = Color.White,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Normal,
                                                    maxLines = 3,
                                                    overflow = TextOverflow.Ellipsis,
                                                    lineHeight = 16.sp
                                                )
                                            }
                                        }
                                        else -> {
                                            val displayMessage = if (tile.liveContent.messages.isNotEmpty()) {
                                                tile.liveContent.messages.getOrNull(messageIndex) ?: tile.liveContent.text
                                            } else {
                                                tile.liveContent.text
                                            }

                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                tile.icon?.let { icon ->
                                                    Image(
                                                        bitmap = icon,
                                                        contentDescription = tile.label,
                                                        modifier = Modifier.size(32.dp)
                                                    )
                                                }

                                                Text(
                                                    text = displayMessage,
                                                    color = Color.White,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 4,
                                                    overflow = TextOverflow.Ellipsis,
                                                    lineHeight = 16.sp
                                                )
                                            }
                                        }
                                    }
                                }
                                LiveTileType.MESSAGE -> {
                                    // Messages tile views (original)
                                    when (state) {
                                        0 -> {
                                            // View 1: Icon + Unread count emphasis (large)
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                // Icon at top
                                                tile.icon?.let { icon ->
                                                    Image(
                                                        bitmap = icon,
                                                        contentDescription = tile.label,
                                                        modifier = Modifier.size(40.dp)
                                                    )
                                                }

                                                // Count at bottom
                                                Column {
                                                    Text(
                                                        text = "${tile.liveContent.count}",
                                                        color = Color.White,
                                                        fontSize = 48.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = if (tile.liveContent.count == 1) "new message" else "new messages",
                                                        color = Color.White.copy(alpha = 0.9f),
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                        }
                                1 -> {
                                    // View 2: Icon + First message with count
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        // Top: Icon and count badge
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            tile.icon?.let { icon ->
                                                Image(
                                                    bitmap = icon,
                                                    contentDescription = tile.label,
                                                    modifier = Modifier.size(36.dp)
                                                )
                                            }
                                            Text(
                                                text = "${tile.liveContent.count}",
                                                color = Color.White,
                                                fontSize = 24.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        // First message preview
                                        Text(
                                            text = tile.liveContent.text,
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Normal,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis,
                                            lineHeight = 16.sp
                                        )
                                    }
                                }
                                else -> {
                                    // View 3: Icon + Cycle through individual messages
                                    val displayMessage = if (tile.liveContent.messages.isNotEmpty()) {
                                        tile.liveContent.messages.getOrNull(messageIndex) ?: tile.liveContent.text
                                    } else {
                                        tile.liveContent.text
                                    }

                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        // Icon at top
                                        tile.icon?.let { icon ->
                                            Image(
                                                bitmap = icon,
                                                contentDescription = tile.label,
                                                modifier = Modifier.size(32.dp)
                                            )
                                        }

                                        // Message text
                                        Text(
                                            text = displayMessage,
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis,
                                            lineHeight = 16.sp
                                        )
                                    }
                                }
                            }
                                }
                                LiveTileType.CALENDAR -> {
                                    // Calendar tile views
                                    when (state) {
                                        0 -> {
                                            // View 1: Icon + Next event
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                tile.icon?.let { icon ->
                                                    Image(
                                                        bitmap = icon,
                                                        contentDescription = tile.label,
                                                        modifier = Modifier.size(40.dp)
                                                    )
                                                }

                                                Text(
                                                    text = tile.liveContent.text,
                                                    color = Color.White,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 4,
                                                    overflow = TextOverflow.Ellipsis,
                                                    lineHeight = 18.sp
                                                )
                                            }
                                        }
                                        1 -> {
                                            // View 2: Icon + Event preview
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                tile.icon?.let { icon ->
                                                    Image(
                                                        bitmap = icon,
                                                        contentDescription = tile.label,
                                                        modifier = Modifier.size(36.dp)
                                                    )
                                                }

                                                Text(
                                                    text = tile.liveContent.text,
                                                    color = Color.White,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Normal,
                                                    maxLines = 3,
                                                    overflow = TextOverflow.Ellipsis,
                                                    lineHeight = 16.sp
                                                )
                                            }
                                        }
                                        else -> {
                                            // View 3: Cycle through individual events
                                            val displayEvent = if (tile.liveContent.messages.isNotEmpty()) {
                                                tile.liveContent.messages.getOrNull(messageIndex) ?: tile.liveContent.text
                                            } else {
                                                tile.liveContent.text
                                            }

                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                tile.icon?.let { icon ->
                                                    Image(
                                                        bitmap = icon,
                                                        contentDescription = tile.label,
                                                        modifier = Modifier.size(32.dp)
                                                    )
                                                }

                                                Text(
                                                    text = displayEvent,
                                                    color = Color.White,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 4,
                                                    overflow = TextOverflow.Ellipsis,
                                                    lineHeight = 16.sp
                                                )
                                            }
                                        }
                                    }
                                }
                                LiveTileType.NEWS -> {
                                    // News tile views
                                    when (state) {
                                        0 -> {
                                            // View 1: Icon + Top headline
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                tile.icon?.let { icon ->
                                                    Image(
                                                        bitmap = icon,
                                                        contentDescription = tile.label,
                                                        modifier = Modifier.size(40.dp)
                                                    )
                                                }

                                                Text(
                                                    text = tile.liveContent.text,
                                                    color = Color.White,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 4,
                                                    overflow = TextOverflow.Ellipsis,
                                                    lineHeight = 18.sp
                                                )
                                            }
                                        }
                                        1 -> {
                                            // View 2: Icon + Second headline
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                tile.icon?.let { icon ->
                                                    Image(
                                                        bitmap = icon,
                                                        contentDescription = tile.label,
                                                        modifier = Modifier.size(36.dp)
                                                    )
                                                }

                                                val secondHeadline = if (tile.liveContent.messages.size > 1) {
                                                    tile.liveContent.messages[1]
                                                } else {
                                                    tile.liveContent.text
                                                }

                                                Text(
                                                    text = secondHeadline,
                                                    color = Color.White,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 3,
                                                    overflow = TextOverflow.Ellipsis,
                                                    lineHeight = 16.sp
                                                )
                                            }
                                        }
                                        else -> {
                                            // View 3: Cycle through headlines
                                            val displayHeadline = if (tile.liveContent.messages.isNotEmpty()) {
                                                tile.liveContent.messages.getOrNull(messageIndex) ?: tile.liveContent.text
                                            } else {
                                                tile.liveContent.text
                                            }

                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                tile.icon?.let { icon ->
                                                    Image(
                                                        bitmap = icon,
                                                        contentDescription = tile.label,
                                                        modifier = Modifier.size(32.dp)
                                                    )
                                                }

                                                Text(
                                                    text = displayHeadline,
                                                    color = Color.White,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 4,
                                                    overflow = TextOverflow.Ellipsis,
                                                    lineHeight = 16.sp
                                                )
                                            }
                                        }
                                    }
                                }
                                LiveTileType.PLAYSTORE -> {
                                    // Play Store tile views
                                    when (state) {
                                        0 -> {
                                            // View 1: Icon + Update count
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                tile.icon?.let { icon ->
                                                    Image(
                                                        bitmap = icon,
                                                        contentDescription = tile.label,
                                                        modifier = Modifier.size(40.dp)
                                                    )
                                                }

                                                Text(
                                                    text = if (tile.liveContent.count > 0) {
                                                        "${tile.liveContent.count} app updates available"
                                                    } else {
                                                        "All apps up to date"
                                                    },
                                                    color = Color.White,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 4,
                                                    overflow = TextOverflow.Ellipsis,
                                                    lineHeight = 16.sp
                                                )
                                            }
                                        }
                                        1 -> {
                                            // View 2: Icon + First update message
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                tile.icon?.let { icon ->
                                                    Image(
                                                        bitmap = icon,
                                                        contentDescription = tile.label,
                                                        modifier = Modifier.size(36.dp)
                                                    )
                                                }

                                                val firstUpdate = if (tile.liveContent.messages.isNotEmpty()) {
                                                    tile.liveContent.messages[0]
                                                } else {
                                                    tile.liveContent.text
                                                }

                                                Text(
                                                    text = firstUpdate,
                                                    color = Color.White,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 4,
                                                    overflow = TextOverflow.Ellipsis,
                                                    lineHeight = 16.sp
                                                )
                                            }
                                        }
                                        else -> {
                                            // View 3: Cycle through update messages
                                            val displayUpdate = if (tile.liveContent.messages.isNotEmpty()) {
                                                tile.liveContent.messages.getOrNull(messageIndex) ?: tile.liveContent.text
                                            } else {
                                                tile.liveContent.text
                                            }

                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                tile.icon?.let { icon ->
                                                    Image(
                                                        bitmap = icon,
                                                        contentDescription = tile.label,
                                                        modifier = Modifier.size(32.dp)
                                                    )
                                                }

                                                Text(
                                                    text = displayUpdate,
                                                    color = Color.White,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 4,
                                                    overflow = TextOverflow.Ellipsis,
                                                    lineHeight = 16.sp
                                                )
                                            }
                                        }
                                    }
                                }
                                LiveTileType.PHONE -> {
                                    // Phone tile views
                                    when (state) {
                                        0 -> {
                                            // View 1: Icon + Recent call text
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                tile.icon?.let { icon ->
                                                    Image(
                                                        bitmap = icon,
                                                        contentDescription = tile.label,
                                                        modifier = Modifier.size(40.dp)
                                                    )
                                                }

                                                Text(
                                                    text = tile.liveContent.text,
                                                    color = Color.White,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 4,
                                                    overflow = TextOverflow.Ellipsis,
                                                    lineHeight = 16.sp
                                                )
                                            }
                                        }
                                        1 -> {
                                            // View 2: Icon + Second call
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                tile.icon?.let { icon ->
                                                    Image(
                                                        bitmap = icon,
                                                        contentDescription = tile.label,
                                                        modifier = Modifier.size(36.dp)
                                                    )
                                                }

                                                val secondCall = if (tile.liveContent.messages.size > 1) {
                                                    tile.liveContent.messages[1]
                                                } else {
                                                    tile.liveContent.text
                                                }

                                                Text(
                                                    text = secondCall,
                                                    color = Color.White,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 4,
                                                    overflow = TextOverflow.Ellipsis,
                                                    lineHeight = 16.sp
                                                )
                                            }
                                        }
                                        else -> {
                                            // View 3: Cycle through calls
                                            val displayCall = if (tile.liveContent.messages.isNotEmpty()) {
                                                tile.liveContent.messages.getOrNull(messageIndex) ?: tile.liveContent.text
                                            } else {
                                                tile.liveContent.text
                                            }

                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                tile.icon?.let { icon ->
                                                    Image(
                                                        bitmap = icon,
                                                        contentDescription = tile.label,
                                                        modifier = Modifier.size(32.dp)
                                                    )
                                                }

                                                Text(
                                                    text = displayCall,
                                                    color = Color.White,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 4,
                                                    overflow = TextOverflow.Ellipsis,
                                                    lineHeight = 16.sp
                                                )
                                            }
                                        }
                                    }
                                }
                                        LiveTileType.CONTACTS -> {
                                            // This should never be reached as CONTACTS is handled separately above
                                        }
                                        LiveTileType.PHOTOS -> {
                                            // This should never be reached as PHOTOS is handled separately above
                                        }
                                    }
                                }
                            }
                        } else {
                // Normal tile without live content (when showLiveContent is false)
                Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            tile.icon?.let { icon ->
                                Image(
                                    bitmap = icon,
                                    contentDescription = tile.label,
                                    modifier = Modifier.size(56.dp)
                                )
                            }

                            Text(
                                text = tile.label,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    // Normal tile without live content (when tile.liveContent is null)
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        tile.icon?.let { icon ->
                            Image(
                                bitmap = icon,
                                contentDescription = tile.label,
                                modifier = Modifier.size(56.dp)
                            )
                        }

                        Text(
                            text = tile.label,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            }
        }

        // Resize icon at bottom-right vertex (half inside, half outside)
        AnimatedVisibility(
            visible = isResizeMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 16.dp, y = 16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(Color.White.copy(alpha = 0.9f), shape = CircleShape)
                    .clickable { onResize() },
                contentAlignment = Alignment.Center
            ) {
                ResizeIcon(modifier = Modifier.size(20.dp))
            }
        }

        // Delete/Unpin icon at top-right vertex (half inside, half outside)
        AnimatedVisibility(
            visible = isResizeMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 16.dp, y = (-16).dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(Color.Red.copy(alpha = 0.9f), shape = CircleShape)
                    .clickable { onDelete() },
                contentAlignment = Alignment.Center
            ) {
                DeleteIcon(modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
fun ResizeIcon(modifier: Modifier = Modifier) {
    Icon(
        imageVector = Icons.Default.ZoomOutMap,
        contentDescription = "Resize",
        tint = Color.Black,
        modifier = modifier
    )
}

@Composable
fun DeleteIcon(modifier: Modifier = Modifier) {
    Icon(
        imageVector = Icons.Default.Close,
        contentDescription = "Delete",
        tint = Color.White,
        modifier = modifier
    )
}