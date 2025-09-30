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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
                .padding(12.dp)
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
                        }

                        if (showLiveContent) {
                            // Live tile with animated content (Windows Phone style)
                            AnimatedContent(
                            targetState = liveContentState,
                            transitionSpec = {
                                // Slide up animation (Windows Phone style)
                                slideInVertically(
                                    initialOffsetY = { fullHeight -> fullHeight },
                                    animationSpec = tween(durationMillis = 500)
                                ) + fadeIn(animationSpec = tween(durationMillis = 300)) togetherWith
                                        slideOutVertically(
                                            targetOffsetY = { fullHeight -> -fullHeight },
                                            animationSpec = tween(durationMillis = 500)
                                        ) + fadeOut(animationSpec = tween(durationMillis = 300))
                            },
                            label = "live_tile_content",
                            modifier = Modifier.fillMaxSize()
                        ) { state ->
                            // Render based on tile type
                            when (tile.liveContent.type) {
                                LiveTileType.WEATHER -> {
                                    // Weather tile views
                                    when (state) {
                                        0 -> {
                                            // View 1: Icon + Temperature (large)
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

        // Resize icon at bottom-right vertex
        AnimatedVisibility(
            visible = isResizeMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomEnd)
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
    }
}

@Composable
fun ResizeIcon(modifier: Modifier = Modifier) {
    // Simple diagonal arrows icon representation
    Box(modifier = modifier) {
        Text(
            text = "⇲",
            fontSize = 16.sp,
            color = Color.Black,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}