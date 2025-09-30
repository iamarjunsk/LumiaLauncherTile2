package com.example.lumialaunchertile.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.fillMaxSize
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
                else -> {
                    // Medium and Wide tiles: Icon at top, label at bottom (Windows Phone style)
                    // Show live content if available
                    if (tile.liveContent != null && tile.liveContent.count > 0) {
                        // Live tile with dynamic content
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Top section: Unread count badge
                            Column {
                                Text(
                                    text = "${tile.liveContent.count}",
                                    color = Color.White,
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (tile.liveContent.count == 1) "new message" else "new messages",
                                    color = Color.White.copy(alpha = 0.9f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Normal
                                )
                            }

                            // Bottom section: Message preview
                            Text(
                                text = tile.liveContent.text,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 14.sp
                            )
                        }
                    } else {
                        // Normal tile without live content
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