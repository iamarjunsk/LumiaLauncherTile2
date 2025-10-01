package com.example.lumialaunchertile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsScreen(
    currentAccentColor: Color,
    currentTileGap: Float,
    onAccentColorChanged: (Color) -> Unit,
    onTileGapChanged: (Float) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedColor by remember { mutableStateOf(currentAccentColor) }
    var tileGap by remember { mutableFloatStateOf(currentTileGap) }

    // Windows Phone accent colors
    val accentColors = listOf(
        Color(0xFF0078D7), // Blue
        Color(0xFF00A3A3), // Teal
        Color(0xFFE74856), // Red
        Color(0xFF107C10), // Green
        Color(0xFFFF8C00), // Orange
        Color(0xFF5E5E5E), // Gray
        Color(0xFF7B1FA2), // Purple
        Color(0xFF0072C6), // Light Blue
        Color(0xFFD83B01), // Orange Red
        Color(0xFF094AB2), // Dark Blue
        Color(0xFFB91D47), // Crimson
        Color(0xFF008272), // Dark Teal
        Color(0xFFF7630C), // Bright Orange
        Color(0xFFFFC40D), // Yellow
        Color(0xFF00BCF2), // Cyan
        Color(0xFF76608A), // Mauve
        Color(0xFFE3008C), // Magenta
        Color(0xFFE81123), // Bright Red
        Color(0xFF00CC6A), // Lime Green
        Color(0xFF68217A)  // Dark Purple
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SETTINGS",
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = Color.White
                    )
                }
            }

            // Accent Color Section
            Text(
                text = "Accent Color",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 32.dp, bottom = 16.dp)
            )

            // Color Grid
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                accentColors.chunked(5).forEach { rowColors ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowColors.forEach { color ->
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (color == selectedColor) 3.dp else 0.dp,
                                        color = Color.White,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        selectedColor = color
                                        onAccentColorChanged(color)
                                    }
                            )
                        }
                    }
                }
            }

            // Tile Gap Section
            Text(
                text = "Tile Spacing",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 48.dp, bottom = 8.dp)
            )

            Text(
                text = "${tileGap.toInt()} dp",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 16.sp,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            Slider(
                value = tileGap,
                onValueChange = {
                    tileGap = it
                    onTileGapChanged(it)
                },
                valueRange = 0f..12f,
                steps = 11,
                colors = SliderDefaults.colors(
                    thumbColor = selectedColor,
                    activeTrackColor = selectedColor,
                    inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Preview hint
            Text(
                text = "Changes apply immediately to the home screen",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 24.dp)
            )
        }
    }
}
